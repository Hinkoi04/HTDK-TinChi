package com.lvtn.authservice.auth.service;

import com.lvtn.authservice.auth.service.impl.JwtServiceImpl;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl();
        ReflectionTestUtils.setField(jwtService, "secret", "my-very-strong-secret-key-that-has-at-least-32-bytes");
        ReflectionTestUtils.setField(jwtService, "expirationMs", 900000L);
    }

    // Tạo token và kiểm tra tính chính xác của các claims
    @Test
    void generateAndExtractClaimsTest() {
        User user = User.builder()
                .id(10L)
                .username("student10")
                .role(UserRole.STUDENT)
                .studentId("SV010")
                .tokenVersion(2)
                .build();

        String token = jwtService.generateAccessToken(user);
        assertThat(token).isNotBlank();

        Claims claims = jwtService.extractAllClaims(token);
        assertThat(claims.getSubject()).isEqualTo("student10");
        assertThat(claims.get("userId", Long.class)).isEqualTo(10L);
        assertThat(claims.get("studentId", String.class)).isEqualTo("SV010");
        assertThat(claims.get("role", String.class)).isEqualTo("STUDENT");
        assertThat(claims.get("tokenVersion", Integer.class)).isEqualTo(2);
    }
}
