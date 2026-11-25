package com.daijia.config;

import com.daijia.common.BizException;
import com.daijia.common.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/** JWT 签发与解析（HS256，无状态令牌） */
@Component
public class JwtUtil {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expire-seconds:86400}")
    private long expireSeconds;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String create(LoginUser u) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + expireSeconds * 1000);
        return Jwts.builder()
                .setSubject(String.valueOf(u.getId()))
                .claim("username", u.getUsername())
                .claim("realName", u.getRealName())
                .claim("roleCode", u.getRoleCode())
                .claim("driverId", u.getDriverId())
                .setIssuedAt(now)
                .setExpiration(exp)
                .signWith(key(), SignatureAlgorithm.HS256)
                .compact();
    }

    public LoginUser parse(String token) {
        try {
            Claims c = Jwts.parserBuilder().setSigningKey(key()).build()
                    .parseClaimsJws(token).getBody();
            Object did = c.get("driverId");
            return new LoginUser(Long.valueOf(c.getSubject()), (String) c.get("username"),
                    (String) c.get("realName"), (String) c.get("roleCode"),
                    did == null ? null : Long.valueOf(String.valueOf(did)));
        } catch (Exception e) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
    }

    public long getExpireSeconds() { return expireSeconds; }
}
