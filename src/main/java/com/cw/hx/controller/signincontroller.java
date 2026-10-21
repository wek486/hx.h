package com.cw.hx.controller;

import com.cw.hx.pojo.Resultful;
import com.cw.hx.service.impl.signImpl;
import lombok.Data;
import org.springframework.web.bind.annotation.*;

@RestController
public class signincontroller {
    private final signImpl siservice;

    public signincontroller(signImpl siservice) {
        this.siservice = siservice;
    }

    @PostMapping("/register")
//    如果是@requestbody的话就能用get方法获取，
    public Resultful register(@RequestBody AuthForm form) {

        siservice.register(form.getUsername(), form.getPassword());
        return Resultful.success();
    }

    @PostMapping("/login")
    public Resultful signin(@RequestBody AuthForm form) {
        return Resultful.success(siservice.sign(form.getUsername(), form.getPassword()));
    }

    @Data
    public static class AuthForm {
        private String username;
        private String password;
    }
}
