package com.cw.hx.social;

import com.cw.hx.utils.jwt;
import com.cw.hx.utils.oss;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FriendWorkIntegrationTest {
    private static final String ADMIN = "it_admin_" + UUID.randomUUID().toString().substring(0, 8);
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0};
    private static final byte[] MP4 = {0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("social.admin-usernames", () -> ADMIN);
    }

    @Autowired JdbcTemplate db;
    @Autowired jwt tokens;
    @Autowired ObjectMapper json;
    @MockitoBean oss storage;
    @LocalServerPort int port;

    private final HttpClient http = HttpClient.newHttpClient();
    private record User(long id, String token) {}
    private record FilePart(String name, byte[] bytes) {}

    private User createUser(String username) {
        db.update("INSERT INTO `user`(username,password) VALUES(?,'unused')", username);
        long id = db.queryForObject("SELECT id FROM `user` WHERE username=?", Long.class, username);
        return new User(id, tokens.jwtUp(id, username));
    }

    private HttpResponse<String> call(String method, String path, User user, Object body) throws Exception {
        return send(method, path, user, "application/json", body == null ? new byte[0] : json.writeValueAsBytes(body));
    }

    private HttpResponse<String> send(String method, String path, User user, String type, byte[] bytes) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .header("Content-Type", type);
        if (user != null) builder.header("Authorization", "Bearer " + user.token());
        return http.send(builder.method(method, HttpRequest.BodyPublishers.ofByteArray(bytes)).build(),
            HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode data(HttpResponse<String> response) throws Exception {
        assertEquals(200, response.statusCode(), response.body());
        JsonNode result = json.readTree(response.body());
        assertEquals(1, result.path("code").asInt(), response.body());
        return result.path("data");
    }

    private HttpResponse<String> upload(String path, User user, String field, FilePart... files) throws Exception {
        String boundary = UUID.randomUUID().toString();
        var body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"title\"\r\n\r\nIntegration video\r\n")
            .getBytes(StandardCharsets.UTF_8));
        for (FilePart file : files) {
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + field + "\"; filename=\""
                + file.name() + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(file.bytes());
            body.write("\r\n".getBytes(StandardCharsets.UTF_8));
        }
        body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return send("POST", path, user, "multipart/form-data; boundary=" + boundary, body.toByteArray());
    }

    @Test
    void publishesMediaAndDismissesOnlyReadReminders() throws Exception {
        when(storage.upload(any(MultipartFile.class), anyString(), anyString()))
            .thenAnswer(invocation -> "https://hx-upload.invalid/" + invocation.getArgument(1));

        User admin = createUser(ADMIN);
        User member = createUser(ADMIN + "_member");
        String batch = "/social/admin/works/batch";
        String memberChat = "/social/chats/" + member.id();
        String adminChat = "/social/chats/" + admin.id();
        String inbox = "/social/chats/inbox";
        try {
            assertEquals(401, upload("/social/works", null, "file", new FilePart("clip.mp4", MP4)).statusCode());
            assertEquals(403, upload(batch, member, "files", new FilePart("art.png", PNG)).statusCode());
            assertEquals(403, call("GET", "/updateOriginalImages", member, null).statusCode());
            verifyNoInteractions(storage);
            var video = data(upload("/social/works", member, "file", new FilePart("clip.mp4", MP4)));
            long workId = video.path("id").asLong();
            assertEquals("video", video.path("mediaType").asText());
            assertEquals(member.id(), video.path("authorUserId").asLong());
            var results = data(upload(batch, admin, "files", new FilePart("art.png", PNG),
                new FilePart("clip.mp4", MP4), new FilePart("wrong.png", MP4)));
            assertTrue(results.get(0).path("ok").asBoolean());
            assertEquals("video", results.get(1).path("work").path("mediaType").asText());
            assertFalse(results.get(2).path("ok").asBoolean());
            verify(storage, times(2)).upload(any(MultipartFile.class), anyString(), eq("video/mp4"));
            verify(storage).upload(any(MultipartFile.class), anyString(), eq("image/png"));
            assertTrue(data(call("GET", "/images/search?content=Integration%20video", null, null)).toString().contains(video.path("url").asText()));

            assertEquals(403, call("POST", memberChat, admin, Map.of("content", "hello")).statusCode());
            String request = "/social/friends/" + member.id() + "/request";
            data(call("PUT", request, admin, null));
            data(call("PUT", request, admin, null));
            assertEquals(1, data(call("GET", "/social/friends", member, null)).size());
            data(call("PATCH", "/social/friends/" + admin.id() + "/request", member, Map.of("accept", true)));
            data(call("POST", memberChat, admin, Map.of("workId", workId)));
            var summary = data(call("GET", inbox, member, null)).get(0);
            long first = summary.path("lastId").asLong();
            assertEquals(1, summary.path("unread").asInt());
            String reminder = adminChat + "/reminder/" + first;
            assertEquals(409, call("DELETE", reminder, member, null).statusCode());
            assertEquals(workId, data(call("GET", adminChat, member, null)).path("messages").get(0).path("workId").asLong());
            data(call("PUT", adminChat + "/read", member, Map.of("through", first)));
            assertEquals(0, data(call("GET", inbox, member, null)).get(0).path("unread").asInt());
            data(call("DELETE", reminder, member, null));
            assertTrue(data(call("GET", inbox, member, null)).isEmpty());
            assertEquals(1, data(call("GET", adminChat, member, null)).path("messages").size());
            data(call("POST", memberChat, admin, Map.of("content", "new message")));
            assertEquals(1, data(call("GET", inbox, member, null)).get(0).path("unread").asInt());
            assertEquals(1, data(call("GET", adminChat + "?after=" + first, member, null)).path("messages").size());
            data(call("PUT", "/social/friends/" + admin.id() + "/block", member, null));
            assertEquals(403, call("POST", memberChat, admin, Map.of("content", "blocked")).statusCode());
        } finally {
            db.update("DELETE FROM hx_chat_state WHERE user_id IN (?,?)", admin.id(), member.id());
            db.update("DELETE FROM hx_chat_message WHERE sender_id IN (?,?)", admin.id(), member.id());
            db.update("DELETE FROM hx_friend WHERE user_low IN (?,?)", admin.id(), member.id());
            for (long id : new long[]{admin.id(), member.id()}) {
                db.update("DELETE FROM acg WHERE url LIKE ?", "https://hx-upload.invalid/works/" + id + "/%");
                db.update("DELETE m FROM hx_work_media m JOIN hx_image i ON i.id=m.image_id JOIN hx_author a ON a.id=i.author_id WHERE a.user_id=?", id);
                db.update("DELETE i FROM hx_image i JOIN hx_author a ON a.id=i.author_id WHERE a.user_id=?", id);
                db.update("DELETE FROM hx_author WHERE user_id=?", id);
                db.update("DELETE FROM `user` WHERE id=?", id);
            }
        }
    }
}

