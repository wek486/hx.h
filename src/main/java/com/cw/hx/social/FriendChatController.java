package com.cw.hx.social;

import com.cw.hx.pojo.Resultful;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/social")
public class FriendChatController {
    private final FriendChatService service;

    public FriendChatController(FriendChatService service) {
        this.service = service;
    }

    public record Decision(Boolean accept) {}
    public record MessageBody(String content, Long workId) {}
    public record ReadBody(long through) {}

    @GetMapping("/friends")
    public Resultful friends(@RequestAttribute("userId") long userId) {
        return Resultful.success(service.friends(userId));
    }

    @GetMapping("/friends/search")
    public Resultful search(@RequestAttribute("userId") long userId, @RequestParam String keyword) {
        return Resultful.success(service.search(userId, keyword));
    }

    @PutMapping("/friends/{peer}/request")
    public Resultful request(@RequestAttribute("userId") long userId, @PathVariable long peer) {
        service.request(userId, peer);
        return Resultful.success();
    }

    @PatchMapping("/friends/{peer}/request")
    public Resultful decide(@RequestAttribute("userId") long userId, @PathVariable long peer, @RequestBody Decision body) {
        if (body.accept() == null) throw new IllegalArgumentException("请选择接受或拒绝");
        service.decide(userId, peer, body.accept());
        return Resultful.success();
    }

    @PutMapping("/friends/{peer}/block")
    public Resultful block(@RequestAttribute("userId") long userId, @PathVariable long peer) {
        service.block(userId, peer, true);
        return Resultful.success();
    }

    @DeleteMapping("/friends/{peer}/block")
    public Resultful unblock(@RequestAttribute("userId") long userId, @PathVariable long peer) {
        service.block(userId, peer, false);
        return Resultful.success();
    }

    @GetMapping("/chats/inbox")
    public Resultful inbox(@RequestAttribute("userId") long userId) {
        return Resultful.success(service.inbox(userId));
    }

    @GetMapping("/chats/{peer}")
    public Resultful chat(@RequestAttribute("userId") long userId, @PathVariable long peer,
                           @RequestParam(required = false) Long before, @RequestParam(required = false) Long after) {
        return Resultful.success(service.chat(userId, peer, before, after));
    }

    @PostMapping("/chats/{peer}")
    public Resultful send(@RequestAttribute("userId") long userId, @PathVariable long peer, @RequestBody MessageBody body) {
        service.send(userId, peer, body.content(), body.workId());
        return Resultful.success();
    }

    @PutMapping("/chats/{peer}/read")
    public Resultful read(@RequestAttribute("userId") long userId, @PathVariable long peer, @RequestBody ReadBody body) {
        service.updateState(userId, peer, body.through(), false);
        return Resultful.success();
    }

    @DeleteMapping("/chats/{peer}/reminder/{through}")
    public Resultful dismiss(@RequestAttribute("userId") long userId, @PathVariable long peer, @PathVariable long through) {
        service.updateState(userId, peer, through, true);
        return Resultful.success();
    }
}
