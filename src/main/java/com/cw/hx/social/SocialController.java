package com.cw.hx.social;

import com.cw.hx.pojo.Resultful;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/social")
public class SocialController {
    private final SocialService service;
    public SocialController(SocialService service) { this.service=service; }
    private long uid(HttpServletRequest request) { return ((Number)request.getAttribute("userId")).longValue(); }
    @GetMapping("/me/permissions") public Resultful permissions(HttpServletRequest r) { return Resultful.success(java.util.Map.of("admin",service.isAdmin(uid(r)))); }
    public record CommentBody(String content) {}
    public record ReviewBody(String status) {}
    @GetMapping("/me/follows") public Resultful follows(HttpServletRequest r,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="100") int size) { return Resultful.success(service.follows(uid(r),page,size)); }
//    对，这里省略了参数名称，Spring 会使用 Java 方法参数名 size 作为请求参数名。
//    @RequestParam(defaultValue = "100") int size
//    相当于：
//    @RequestParam(name = "size", defaultValue = "100") int size
    @PutMapping("/authors/{id}/follow") public Resultful follow(HttpServletRequest r,@PathVariable long id) { service.follow(uid(r),id,true); return Resultful.success(); }
    @DeleteMapping("/authors/{id}/follow") public Resultful unfollow(HttpServletRequest r,@PathVariable long id) { service.follow(uid(r),id,false); return Resultful.success(); }
    @GetMapping("/me/likes") public Resultful likes(HttpServletRequest r,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="100") int size) { return Resultful.success(service.likes(uid(r),page,size)); }
    @PutMapping("/images/{id}/like") public Resultful like(HttpServletRequest r,@PathVariable long id) { return Resultful.success(service.like(uid(r),id,true)); }
    @DeleteMapping("/images/{id}/like") public Resultful unlike(HttpServletRequest r,@PathVariable long id) { return Resultful.success(service.like(uid(r),id,false)); }
    @GetMapping("/images/{id}") public Resultful image(@PathVariable long id) { return Resultful.success(service.image(id)); }
    @GetMapping("/images/{id}/comments") public Resultful comments(HttpServletRequest r,@PathVariable long id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="newest") String sort) { return Resultful.success(service.comments((Long)r.getAttribute("userId"),id,page,size,sort)); }
    @PostMapping("/images/{id}/comments") public Resultful comment(HttpServletRequest r,@PathVariable long id,@RequestBody CommentBody body) { service.comment(uid(r),id,body.content()); return Resultful.success("已提交，审核通过后公开"); }
    @DeleteMapping("/comments/{id}") public Resultful delete(HttpServletRequest r,@PathVariable long id) { service.deleteComment(uid(r),id); return Resultful.success(); }
    @GetMapping("/admin/comments") public Resultful pending(HttpServletRequest r,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size) { return Resultful.success(service.pending(uid(r),page,size)); }
    @PatchMapping("/admin/comments/{id}") public Resultful review(HttpServletRequest r,@PathVariable long id,@RequestBody ReviewBody body) { service.review(uid(r),id,body.status()); return Resultful.success(); }
}
