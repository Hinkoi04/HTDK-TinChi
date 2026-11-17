package com.lvtn.authservice.auth.controller;

import com.lvtn.authservice.auth.dto.LoginRequest;
import com.lvtn.authservice.auth.dto.LoginResponse;
import com.lvtn.authservice.auth.dto.LogoutRequest;
import com.lvtn.authservice.auth.dto.RefreshTokenRequest;
import com.lvtn.authservice.auth.service.AuthService;
import com.lvtn.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

// Tiếp nhận các yêu cầu xác thực người dùng
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // Đăng nhập hệ thống
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        String clientIp = extractClientIp(servletRequest);
        String correlationId = resolveCorrelationId(servletRequest);
        LoginResponse response = authService.login(request, clientIp);
        return ResponseEntity.ok(ApiResponse.success("Đăng nhập thành công.", response, correlationId));
    }

    // Xoay vòng Refresh Token, trả về cặp token mới
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest servletRequest
    ) {
        String correlationId = resolveCorrelationId(servletRequest);
        LoginResponse response = authService.refresh(request.refreshToken());
        return ResponseEntity.ok(ApiResponse.success("Làm mới token thành công.", response, correlationId));
    }

    // Đăng xuất và thu hồi Refresh Token
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody LogoutRequest request,
            HttpServletRequest servletRequest
    ) {
        String correlationId = resolveCorrelationId(servletRequest);
        authService.logout(request.refreshToken());
        return ResponseEntity.ok(ApiResponse.success("Đăng xuất thành công.", null, correlationId));
    }

    // Lấy địa chỉ IP của client (xử lý proxy/gateway)
    private String extractClientIp(HttpServletRequest request) {
        if (request == null) return null;
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isBlank()) {
            return xRealIp.trim();
        }
        return request.getRemoteAddr();
    }

    // Lấy hoặc tạo mới correlation ID cho request
    private String resolveCorrelationId(HttpServletRequest request) {
        String id = request.getHeader("X-Correlation-Id");
        return (id != null && !id.isBlank()) ? id : UUID.randomUUID().toString();
    }
}
