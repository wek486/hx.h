package com.cw.hx.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Component
public class jwt {
    private final SecretKey key;
    private final long expireHours;

    public jwt(@Value("${jwt.secret}") String secret,
               @Value("${jwt.expire-hours}") long expireHours) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        if (expireHours < 1) throw new IllegalArgumentException("JWT有效期必须大于0小时");
        this.expireHours = expireHours;
    }

    public String jwtUp(Long userId, String username) {
        return jwtUp(userId, username, 0);
    }

    public String jwtUp(Long userId, String username, long version) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("ver", version)
                .claim("id", userId)
                .claim("username", username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expireHours, ChronoUnit.HOURS)))
                .signWith(key)
                .compact();
    }
//    所以，ver 不是 JWT 必须有的字段，而是你项目为“主动使旧登录失效”增加的机制。 每次普通登录不需要加一；需要让已有 token 全部失效时才递增。
    // 后续受保护的接口应调用此方法验证签名和有效期，再读取身份。
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
