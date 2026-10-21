package com.cw.hx.pojo;
//实现登录信息返回的类定义
import lombok.Data;

@Data
public class UserAccount {
    private Long id;
    private String username;
    private String password;
}
