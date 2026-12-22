package com.lvtn.authservice.user.dto;

import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
import com.lvtn.authservice.user.entity.UserStatus;

import java.time.Instant;

// DTO thông tin tài khoản người dùng dành cho Admin
public record UserAdminResponse(
        Long id,
        String username,
        String fullName,
        UserRole role,
        String studentId,
        UserStatus status,
        Integer failedLoginCount,
        Boolean mustChangePassword,
        Instant lastLoginAt,
        Instant createdAt
) {
    public static UserAdminResponse from(User user) {
        return new UserAdminResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getStudentId(),
                user.getStatus(),
                user.getFailedLoginCount(),
                user.getMustChangePassword(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
