package com.cw.hx.account;
import com.cw.hx.pojo.Resultful;
import com.cw.hx.social.SocialService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;
//与个人主页相关的我直接写入一张表里面，后面要个人信息就对表操作，不用全局的实现类
@RestController
@RequestMapping("/account")
public class AccountController {
 private final AccountService service;
 private final SocialService social;
 public AccountController(AccountService service,SocialService social){this.service=service;this.social=social;}
 long uid(HttpServletRequest r){return ((Number)r.getAttribute("userId")).longValue();}
 public record ProfileBody(String nickname,String bio){}
 public record PasswordBody(String oldPassword,String newPassword){}
 @GetMapping("/me") public Resultful me(HttpServletRequest r){return Resultful.success(service.profile(uid(r)));}
 @PutMapping("/me") public Resultful update(HttpServletRequest r,@RequestBody ProfileBody body){return Resultful.success(service.update(uid(r),body.nickname(),body.bio()));}
 @PutMapping("/password") public Resultful password(HttpServletRequest r,@RequestBody PasswordBody body){service.password(uid(r),body.oldPassword(),body.newPassword());return Resultful.success();}
 @PostMapping("/avatar") public Resultful avatar(HttpServletRequest r,@RequestParam("file") MultipartFile file) throws Exception{return Resultful.success(service.avatar(uid(r),file));}
 @GetMapping("/avatars/{id}") public ResponseEntity<byte[]> avatar(@PathVariable long id){return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noCache()).body(service.avatarBytes(id));}
 @GetMapping("/activity") public Resultful activity(HttpServletRequest r){return Resultful.success(Map.of("likes",social.likes(uid(r),1,6),"comments",service.recentComments(uid(r))));}
}
