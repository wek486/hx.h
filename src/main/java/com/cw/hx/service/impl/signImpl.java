package com.cw.hx.service.impl;

import com.cw.hx.mapper.loginmapper;
import com.cw.hx.pojo.UserAccount;
import com.cw.hx.service.interf.sign;
import com.cw.hx.utils.jwt;
import lombok.Data;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.util.Map;
@Data
@Service
public class signImpl implements sign {

    private final jwt jwt1;
    private final com.cw.hx.account.AccountService accounts;
    private final loginmapper li;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String dummyHash = encoder.encode("unregistered-user-password");
//    这行代码生成一个用于校验的假密码哈希，并保存下来：
    public signImpl(jwt jwt1, loginmapper li, com.cw.hx.account.AccountService accounts) {
        this.jwt1 = jwt1;
        this.accounts = accounts;
        this.li = li;
    }

    @Override
    public void register(String username, String password) {
        username = checkInput(username, password);
        if (li.findByUsername(username) != null) {
            throw new IllegalArgumentException("用户名已被注册");
        }
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        try {
            li.regist(user);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("用户名已被注册");
        }
    }
//这里把jwt的claims利用起来了，后面业务可以用var 变量名=tokens.parse(传入token).getSubject()然后得到的是字符，后面有需求要转成其他类型
    @Override
    public Map<String, Object> sign(String username, String password) {
        username = checkInput(username, password);
        UserAccount user = li.findByUsername(username);
        boolean matches = encoder.matches(password, user == null ? dummyHash : user.getPassword());//通过判断user是否为空，加上dummyhash实现给空的或者错误的用户增加密码判断时间增加安全性
        if (user == null || !matches) {
            throw new IllegalArgumentException("账号或密码错误");
        }
        String token=jwt1.jwtUp(user.getId(), user.getUsername(), accounts.version(user.getId()));
        return Map.of(
                "token", token,
                "user", accounts.profile(user.getId())
        );
    }
//对输入的信息初次处理判断合不合理
    private String checkInput(String username, String password) {
        if (username == null || !username.trim().matches("[A-Za-z0-9_]{3,32}")) {
            throw new IllegalArgumentException("用户名需为3～32位字母、数字或下划线");
        }
        if (password == null || password.length() < 8 || password.length() > 64 || password.isBlank()) {
            throw new IllegalArgumentException("密码需为8～64位，且不能全为空格");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("密码过长，请缩短后重试");
        }
        return username.trim();
    }
}
