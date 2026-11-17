package com.lvtn.authservice.auth.dto;

import jakarta.validation.constraints.NotBlank;

// Yêu cầu làm mới Access Token bằng Refresh Token
public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token không được để trống")
        String refreshToken
) {}
