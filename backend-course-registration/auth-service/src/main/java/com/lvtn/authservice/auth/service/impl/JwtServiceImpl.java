package com.lvtn.authservice.auth.service.impl;

import com.lvtn.authservice.auth.service.JwtService;
import com.lvtn.authservice.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;

// Cài đặt xử lý tạo và giải mã JWT
@Service
public class JwtServiceImpl implements JwtService {

    @Value("${jwt.secret:default_secret_key_at_least_32_bytes_long_123456}")
    private String secret;

    @Value("${jwt.expiration:900000}")
    private long expirationMs;

    // Tạo access token chứa các claims người dùng
    @Override
    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(expirationMs);

        return Jwts.builder()
                .subject(user.getUsername())
                .claim("userId", user.getId())
                .claim("username", user.getUsername())
                .claim("studentId", user.getStudentId())
                .claim("role", user.getRole().name())
                .claim("tokenVersion", user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    // Trích xuất toàn bộ claims từ token
    @Override
    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Lấy thời hạn access token theo giây
    @Override
    public long getAccessTokenExpirationSeconds() {
        return expirationMs / 1000;
    }

    // Tạo SecretKey đảm bảo đủ độ dài 256 bits cho HS256
    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            try {
                keyBytes = MessageDigest.getInstance("SHA-256").digest(keyBytes);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("Thuật toán SHA-256 không khả dụng", e);
            }
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
