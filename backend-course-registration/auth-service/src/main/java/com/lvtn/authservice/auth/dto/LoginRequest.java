package com.lvtn.authservice.auth.dto;

import jakarta.validation.constraints.NotBlank;

// DTO yêu cầu đăng nhập
public record LoginRequest(
        @NotBlank(message = "Tên đăng nhập không được để trống.")
        String username,

        @NotBlank(message = "Mật khẩu không được để trống.")
        String password
) {}
