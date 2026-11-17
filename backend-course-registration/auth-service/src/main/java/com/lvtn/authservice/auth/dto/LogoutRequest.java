package com.lvtn.authservice.auth.dto;

import jakarta.validation.constraints.NotBlank;

// Yêu cầu đăng xuất, thu hồi Refresh Token
public record LogoutRequest(
        @NotBlank(message = "Refresh token không được để trống")
        String refreshToken
) {}
