package com.lvtn.authservice.user.dto;

import com.lvtn.authservice.user.entity.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// DTO yêu cầu tạo tài khoản sinh viên hoặc admin mới
public record CreateUserRequest(
        @NotBlank(message = "Tên đăng nhập không được để trống.")
        @Size(max = 50, message = "Tên đăng nhập tối đa 50 ký tự.")
        String username,

        @NotBlank(message = "Mật khẩu không được để trống.")
        @Size(min = 6, max = 100, message = "Mật khẩu phải từ 6 đến 100 ký tự.")
        String password,

        @NotBlank(message = "Họ và tên không được để trống.")
        @Size(max = 100, message = "Họ và tên tối đa 100 ký tự.")
        String fullName,

        @NotNull(message = "Vai trò không được để trống.")
        UserRole role,

        @Size(max = 50, message = "Mã sinh viên tối đa 50 ký tự.")
        String studentId
) {}
