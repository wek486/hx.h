package com.cw.hx.account;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;
import java.net.http.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class LocalCorsIntegrationTest {
    @LocalServerPort int port;
    @Test void allowPagesPreflightAndRejectUnknownOrigin() throws Exception {
        HttpClient client=HttpClient.newHttpClient();
        String url="http://127.0.0.1:"+port+"/account/me";
        var allowed=client.send(HttpRequest.newBuilder(URI.create(url))
            .header("Origin","https://wek486.github.io")
            .header("Access-Control-Request-Method","PUT")
            .header("Access-Control-Request-Headers","authorization,content-type")
            .method("OPTIONS",HttpRequest.BodyPublishers.noBody()).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,allowed.statusCode());
        assertEquals("https://wek486.github.io",allowed.headers().firstValue("Access-Control-Allow-Origin").orElse(""));
        var rejected=client.send(HttpRequest.newBuilder(URI.create(url))
            .header("Origin","https://untrusted.example")
            .header("Access-Control-Request-Method","PUT")
            .method("OPTIONS",HttpRequest.BodyPublishers.noBody()).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(403,rejected.statusCode());
        var protectedRequest=client.send(HttpRequest.newBuilder(URI.create(url))
            .header("Origin","https://wek486.github.io").GET().build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(401,protectedRequest.statusCode());
        assertEquals("https://wek486.github.io",protectedRequest.headers().firstValue("Access-Control-Allow-Origin").orElse(""));
    }
}
