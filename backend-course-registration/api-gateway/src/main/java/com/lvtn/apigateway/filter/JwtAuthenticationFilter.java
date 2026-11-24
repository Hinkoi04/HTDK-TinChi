package com.lvtn.apigateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.api.ApiResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

// Filter xác thực chữ ký JWT và chuyển tiếp thông tin định danh người dùng
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Value("${jwt.secret:default_secret_key_at_least_32_bytes_long_123456}")
    private String secret;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    // Kiểm tra tính hợp lệ của token và gắn header danh tính
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        String correlationId = resolveCorrelationId(request);

        // Bỏ qua kiểm tra cho các endpoint public và CORS preflight
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || isWhitelisted(path)) {
            HeaderMapRequestWrapper requestWrapper = new HeaderMapRequestWrapper(request);
            requestWrapper.addHeader("X-Correlation-Id", correlationId);
            response.setHeader("X-Correlation-Id", correlationId);
            filterChain.doFilter(requestWrapper, response);
            return;
        }

        // Trích xuất Bearer token từ header
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Yêu cầu cung cấp mã xác thực hợp lệ (Authorization header).", correlationId);
            return;
        }

        String token = authHeader.substring(7).trim();

        try {
            // Xác thực chữ ký token bằng secret key
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            // Trích xuất các claims định danh người dùng
            Object userIdObj = claims.get("userId");
            String userId = userIdObj != null ? String.valueOf(userIdObj) : "";
            String username = claims.get("username", String.class);
            if (username == null) {
                username = claims.getSubject();
            }
            String studentId = claims.get("studentId", String.class);
            String role = claims.get("role", String.class);
            Object tokenVersionObj = claims.get("tokenVersion");
            String tokenVersion = tokenVersionObj != null ? String.valueOf(tokenVersionObj) : "0";

            // Gắn thông tin định danh vào request headers
            HeaderMapRequestWrapper requestWrapper = new HeaderMapRequestWrapper(request);
            requestWrapper.addHeader("X-User-Id", userId);
            requestWrapper.addHeader("X-Username", username != null ? username : "");
            requestWrapper.addHeader("X-Student-Id", studentId != null ? studentId : "");
            requestWrapper.addHeader("X-User-Role", role != null ? role : "");
            requestWrapper.addHeader("X-Token-Version", tokenVersion);
            requestWrapper.addHeader("X-Correlation-Id", correlationId);
            response.setHeader("X-Correlation-Id", correlationId);

            filterChain.doFilter(requestWrapper, response);

        } catch (ExpiredJwtException e) {
            log.warn("Mã truy cập đã hết hạn: {}", e.getMessage());
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED",
                    "Mã truy cập đã hết hạn.", correlationId);
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Mã xác thực không hợp lệ: {}", e.getMessage());
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Mã xác thực không hợp lệ.", correlationId);
        }
    }

    // Danh sách đường dẫn công khai không cần xác thực
    private boolean isWhitelisted(String path) {
        return path.equals("/api/auth/login")
                || path.equals("/api/auth/refresh")
                || path.startsWith("/ws/")
                || path.equals("/ws")
                || path.startsWith("/actuator");
    }

    // Lấy hoặc tạo correlation ID cho request
    private String resolveCorrelationId(HttpServletRequest request) {
        String id = request.getHeader("X-Correlation-Id");
        return (id != null && !id.isBlank()) ? id : UUID.randomUUID().toString();
    }

    // Ghi response lỗi chuẩn ApiResponse
    private void writeErrorResponse(
            HttpServletResponse response,
            HttpStatus status,
            String errorCode,
            String message,
            String correlationId
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("X-Correlation-Id", correlationId);

        ApiResponse<Void> apiResponse = ApiResponse.error(errorCode, message, correlationId);
        response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
    }

    // Tạo SecretKey HS256 từ chuỗi cấu hình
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
