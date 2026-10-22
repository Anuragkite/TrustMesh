package com.trustmesh.common.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.opensaml.soap.wstrust.Claims;
import org.springframework.stereotype.Service;

import com.trustmesh.common.config.AppProperties;
import com.trustmesh.common.enums.Role;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final SecretKey key;
    private final Duration expiry;

    public JwtService(AppProperties props) {
        byte[] secretBytes = props.jwt().secret().getBytes(StandardCharsets.UTF_8);
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.expiry = Duration.ofMinutes(props.jwt().expiryMinutes());
    }

    public String issue(Long userId, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiry)))
                .signWith(key)
                .compact();
    }

    public AuthUser parse(String token) {
        Claims claims = (Claims) Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long userId = Long.valueOf(((io.jsonwebtoken.Claims) claims).getSubject());
        Role role = Role.valueOf(((io.jsonwebtoken.Claims) claims).get("role", String.class));
        return new AuthUser(userId, role);
    }
}