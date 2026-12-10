package com.spendwise.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final AuthProperties authProperties;
    private final SecretKey key;

    public JwtService(AuthProperties authProperties) {
        this.authProperties = authProperties;
        byte[] secretBytes = authProperties.getJwtSecret().getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("spendwise.auth.jwt-secret must be at least 32 characters");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
    }

    public String createToken(String username) {
        Instant now = Instant.now();
        Instant expires = now.plusSeconds(authProperties.getJwtTtlSeconds());
        return Jwts.builder()
                .subject(username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expires))
                .signWith(key)
                .compact();
    }

    public Instant expiresAt() {
        return Instant.now().plusSeconds(authProperties.getJwtTtlSeconds());
    }

    public String validateAndGetSubject(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }
}
