package com.lvtn.authservice.auth.dto;

import com.lvtn.authservice.user.entity.UserRole;

// Thông tin tóm tắt người dùng trả về sau đăng nhập
public record UserSummaryDto(
        Long userId,
        String username,
        String fullName,
        UserRole role,
        String studentId
) {}
