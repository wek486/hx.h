package com.cw.hx.account;
import com.cw.hx.utils.jwt;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.io.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountIntegrationTest {
 @Autowired JdbcTemplate db;
 @Autowired jwt tokens;
 @Autowired ObjectMapper json;
 @LocalServerPort int port;
 final HttpClient client=HttpClient.newHttpClient();
 HttpResponse<String> call(String method,String path,String token,Object body) throws Exception {
  var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).header("Content-Type","application/json");
  if(token!=null)b.header("Authorization","Bearer "+token);
  return client.send(b.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build(),HttpResponse.BodyHandlers.ofString());
 }
 @SuppressWarnings("unchecked") Map<String,Object> data(HttpResponse<String> r){ assertEquals(200,r.statusCode(),r.body());var m=json.readValue(r.body(),Map.class);assertEquals(1,((Number)m.get("code")).intValue(),r.body());return (Map<String,Object>)m.get("data"); }
 HttpResponse<byte[]> upload(String token,byte[] bytes) throws Exception {
  String boundary="HxTestBoundary";var out=new ByteArrayOutputStream();out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"avatar.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes());out.write(bytes);out.write(("\r\n--"+boundary+"--\r\n").getBytes());
  return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/account/avatar")).header("Authorization","Bearer "+token).header("Content-Type","multipart/form-data; boundary="+boundary).POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build(),HttpResponse.BodyHandlers.ofByteArray());
 }
 @Test void profilesAvatarAndPasswordRevocation() throws Exception {
  String name="it_p_"+UUID.randomUUID().toString().replace("-","").substring(0,12);long uid=0;
  try {
   db.update("INSERT INTO `user`(username,password) VALUES(?,?)",name,new BCryptPasswordEncoder().encode("OldPassword_2026"));uid=db.queryForObject("SELECT id FROM `user` WHERE username=?",Long.class,name);
   String token=tokens.jwtUp(uid,name);
   assertEquals(401,call("GET","/account/me",null,null).statusCode());
   assertEquals(name,data(call("GET","/account/me",token,null)).get("username"));
   var saved=data(call("PUT","/account/me",token,Map.of("nickname","新的昵称","bio","喜欢蓝色与风景")));
   assertEquals("新的昵称",saved.get("nickname"));assertFalse(saved.containsKey("password"));assertFalse(saved.containsKey("avatar"));
   var denied=call("PUT","/account/password",token,Map.of("oldPassword","wrong","newPassword","NewPassword_2026"));assertTrue(denied.body().contains("当前密码不正确"));
   var bad=upload(token,"not an image".getBytes());assertTrue(new String(bad.body(),java.nio.charset.StandardCharsets.UTF_8).contains("无法识别"));
   var bytes=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(80,40,BufferedImage.TYPE_INT_RGB),"png",bytes);
   var uploaded=upload(token,bytes.toByteArray());assertEquals(200,uploaded.statusCode());assertTrue(new String(uploaded.body(),java.nio.charset.StandardCharsets.UTF_8).contains("avatarUrl"));
   String avatar=(String)data(call("GET","/account/me",token,null)).get("avatarUrl");
   var image=client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+avatar.substring(4))).GET().build(),HttpResponse.BodyHandlers.ofByteArray());assertEquals(200,image.statusCode());var decoded=ImageIO.read(new ByteArrayInputStream(image.body()));assertEquals(40,decoded.getWidth());assertEquals(40,decoded.getHeight());
   assertEquals(200,call("PUT","/account/password",token,Map.of("oldPassword","OldPassword_2026","newPassword","NewPassword_2026")).statusCode());
   assertEquals(401,call("GET","/account/me",token,null).statusCode());
   var login=data(call("POST","/login",null,Map.of("username",name,"password","NewPassword_2026")));
   assertNotNull(data(call("GET","/account/me",(String)login.get("token"),null)));
   assertTrue(call("POST","/login",null,Map.of("username",name,"password","OldPassword_2026")).body().contains("账号或密码错误"));
  } finally { if(uid!=0){db.update("DELETE FROM hx_profile WHERE user_id=?",uid);db.update("DELETE FROM `user` WHERE id=?",uid);} }
 }
}
