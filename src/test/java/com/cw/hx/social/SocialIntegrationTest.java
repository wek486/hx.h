package com.cw.hx.social;

import com.cw.hx.utils.jwt;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class SocialIntegrationTest {
    static final String ADMIN="it_a_"+UUID.randomUUID().toString().replace("-","").substring(0,12);
    @DynamicPropertySource static void props(DynamicPropertyRegistry r) {
        r.add("social.admin-usernames",()->ADMIN);
        r.add("social.sensitive-words",()->"测试敏感词");
    }
    @Autowired JdbcTemplate db;
    @Autowired jwt tokens;
    @Autowired ObjectMapper json;
    @LocalServerPort int port;
    final HttpClient client=HttpClient.newHttpClient();
    HttpResponse<String> call(String method,String path,String token,Object body) throws Exception {
        var builder=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path));
        if(token!=null) builder.header("Authorization","Bearer "+token);
        builder.header("Content-Type","application/json");
        return client.send(builder.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build(),HttpResponse.BodyHandlers.ofString());
    }
    @SuppressWarnings("unchecked") Map<String,Object> data(HttpResponse<String> r) {
        assertEquals(200,r.statusCode(),r.body());
        var response=json.readValue(r.body(),Map.class);
        assertEquals(1,((Number)response.get("code")).intValue(),r.body());
        return (Map<String,Object>)response;
    }
    @Test void socialFlowsAndAuthorization() throws Exception {
        String peer=ADMIN+"b", password="TestPassword_2026";
        List<Long> ids=new ArrayList<>();
        try {
            for(String name:List.of(ADMIN,peer)) {
                db.update("INSERT INTO `user`(username,password) VALUES(?,?)",name,new BCryptPasswordEncoder().encode(password));
                ids.add(db.queryForObject("SELECT id FROM `user` WHERE username=?",Long.class,name));
            }
            long admin=ids.get(0), user=ids.get(1);
            String a=tokens.jwtUp(admin,ADMIN), b=tokens.jwtUp(user,peer);
            data(call("POST","/login",null,Map.of("username",peer,"password",password)));
            var catalog=data(call("GET","/get_image_list?sort=news",null,null));
            var images=(List<?>)catalog.get("data"); assertFalse(images.isEmpty());
            var first=(Map<?,?>)images.get(0);
            long imageId=((Number)first.get("id")).longValue(), authorId=((Number)first.get("authorId")).longValue();
            assertEquals(401,call("PUT","/social/images/"+imageId+"/like",null,null).statusCode());
            assertEquals(401,call("GET","/social/me/likes","invalid",null).statusCode());
            var likeResult=(Map<?,?>)data(call("PUT","/social/images/"+imageId+"/like",b,null)).get("data");
            assertEquals(((Number)first.get("likes")).longValue()+1,((Number)likeResult.get("likes")).longValue());
            data(call("PUT","/social/images/"+imageId+"/like",b,null));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM hx_like WHERE user_id=? AND image_id=?",Integer.class,user,imageId));
            assertEquals(0,((List<?>)data(call("GET","/social/me/likes",a,null)).get("data")).size());
            data(call("PUT","/social/authors/"+authorId+"/follow",b,null));
            data(call("PUT","/social/authors/"+authorId+"/follow",b,null));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM hx_follow WHERE user_id=? AND author_id=?",Integer.class,user,authorId));
            var followed=(List<?>)data(call("GET","/social/me/follows",b,null)).get("data");
            assertEquals(1,followed.size());
            var author=(Map<?,?>)followed.get(0);
            assertEquals("id:"+authorId,author.get("key"));
            assertNotNull(author.get("image"));
            var liked=(List<?>)data(call("GET","/social/me/likes",b,null)).get("data");
            assertEquals(1,liked.size());
            assertEquals("id:"+imageId,((Map<?,?>)liked.get(0)).get("key"));
            assertNotNull(((Map<?,?>)liked.get(0)).get("image"));
            assertEquals(404,call("PUT","/social/authors/9223372036854775807/follow",b,null).statusCode());
            assertEquals(0,((List<?>)data(call("GET","/social/me/follows",a,null)).get("data")).size());
            String marker="测试敏感词 "+UUID.randomUUID();
            data(call("POST","/social/images/"+imageId+"/comments",b,Map.of("content",marker)));
            long cid=db.queryForObject("SELECT id FROM hx_comment WHERE user_id=?",Long.class,user);
            assertEquals("PENDING",db.queryForObject("SELECT status FROM hx_comment WHERE id=?",String.class,cid));
            assertTrue(db.queryForObject("SELECT flag FROM hx_comment WHERE id=?",String.class,cid).contains("词库"));
            assertFalse(call("GET","/social/images/"+imageId+"/comments",null,null).body().contains(marker));
            assertTrue(call("GET","/social/images/"+imageId+"/comments",b,null).body().contains(marker));
            assertEquals(429,call("POST","/social/images/"+imageId+"/comments",b,Map.of("content","too fast")).statusCode());
            assertEquals(403,call("PATCH","/social/admin/comments/"+cid,b,Map.of("status","APPROVED")).statusCode());
            assertEquals(404,call("DELETE","/social/comments/"+cid,a,null).statusCode());
            data(call("PATCH","/social/admin/comments/"+cid,a,Map.of("status","APPROVED")));
            assertTrue(call("GET","/social/images/"+imageId+"/comments",null,null).body().contains(marker));
            assertEquals(409,call("PATCH","/social/admin/comments/"+cid,a,Map.of("status","REJECTED")).statusCode());
            data(call("DELETE","/social/comments/"+cid,b,null));
            data(call("DELETE","/social/images/"+imageId+"/like",b,null));
            data(call("DELETE","/social/authors/"+authorId+"/follow",b,null));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM hx_like WHERE user_id=?",Integer.class,user));
        } finally {
            // Only remove the accounts and relationships created by this test.
            for(long id:ids) {
                db.update("DELETE FROM hx_comment WHERE user_id=?",id);
                db.update("DELETE FROM hx_like WHERE user_id=?",id);
                db.update("DELETE FROM hx_follow WHERE user_id=?",id);
                db.update("DELETE FROM hx_profile WHERE user_id=?",id);
                db.update("DELETE FROM `user` WHERE id=?",id);
            }
        }
    }
}
