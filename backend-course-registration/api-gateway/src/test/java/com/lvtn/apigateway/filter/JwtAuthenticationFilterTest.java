package com.lvtn.apigateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

// Unit test cho JwtAuthenticationFilter
class JwtAuthenticationFilterTest {

    private JwtAuthenticationFilter filter;
    private final String secret = "test_secret_key_at_least_32_bytes_long_123456";
    private SecretKey key;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter();
        ReflectionTestUtils.setField(filter, "secret", secret);
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // Tạo token JWT mẫu hợp lệ
    private String createToken(Long userId, String username, String studentId, String role, int tokenVersion, long ttlMillis) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("username", username)
                .claim("studentId", studentId)
                .claim("role", role)
                .claim("tokenVersion", tokenVersion)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(ttlMillis)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void doFilter_whitelistEndpoint_bypassesAuth() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("X-Correlation-Id")).isNotBlank();
    }

    @Test
    void doFilter_optionsMethod_bypassesAuth() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/courses/semesters");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void doFilter_missingAuthHeader_returnsUnauthorized() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/courses/semesters");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED");
    }

    @Test
    void doFilter_invalidAuthHeaderFormat_returnsUnauthorized() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/courses/semesters");
        request.addHeader("Authorization", "Basic some_credentials");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED");
    }

    @Test
    void doFilter_expiredToken_returnsTokenExpired() throws ServletException, IOException {
        String expiredToken = createToken(1L, "student1", "SV001", "STUDENT", 0, -1000);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/courses/semesters");
        request.addHeader("Authorization", "Bearer " + expiredToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("TOKEN_EXPIRED");
    }

    @Test
    void doFilter_tamperedToken_returnsUnauthorized() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/courses/semesters");
        request.addHeader("Authorization", "Bearer malformed.jwt.token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED");
    }

    @Test
    void doFilter_validToken_attachesIdentityHeadersAndContinuesChain() throws ServletException, IOException {
        String token = createToken(101L, "student1", "SV001", "STUDENT", 2, 60000);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/enrollments");
        request.addHeader("Authorization", "Bearer " + token);
        request.addHeader("X-Correlation-Id", "corr-test-999");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<HttpServletRequest> interceptedRequest = new AtomicReference<>();
        FilterChain chain = (req, res) -> interceptedRequest.set((HttpServletRequest) req);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(interceptedRequest.get()).isNotNull();

        HttpServletRequest wrapped = interceptedRequest.get();
        assertThat(wrapped.getHeader("X-User-Id")).isEqualTo("101");
        assertThat(wrapped.getHeader("X-Username")).isEqualTo("student1");
        assertThat(wrapped.getHeader("X-Student-Id")).isEqualTo("SV001");
        assertThat(wrapped.getHeader("X-User-Role")).isEqualTo("STUDENT");
        assertThat(wrapped.getHeader("X-Token-Version")).isEqualTo("2");
        assertThat(wrapped.getHeader("X-Correlation-Id")).isEqualTo("corr-test-999");
    }
}
