package com.syntaxerror.api.admin;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

@Component
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final Duration lifetime;

    public JwtService(AdminProperties properties) {
        String secret = properties.jwtSecret() == null ? "" : properties.jwtSecret();
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        this.key = bytes.length >= MIN_SECRET_BYTES ? Keys.hmacShaKeyFor(bytes) : null;
        this.lifetime = Duration.ofMinutes(properties.tokenMinutes() > 0 ? properties.tokenMinutes() : 120);
    }

    public boolean isConfigured() {
        return key != null;
    }

    public String issue(String subject) {
        requireKey();
        Date now = new Date();
        return Jwts.builder()
                .subject(subject)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + lifetime.toMillis()))
                .signWith(key)
                .compact();
    }

    /** 서명과 만료를 검사하고 subject 를 돌려준다. 올바르지 않으면 예외를 던진다. */
    public String verify(String token) {
        requireKey();
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
    }

    private void requireKey() {
        if (key == null) {
            throw new IllegalStateException("JWT_SECRET 이 없거나 32자보다 짧아요.");
        }
    }
}
