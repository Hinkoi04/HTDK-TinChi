package com.lvtn.authservice.user.service;

import com.lvtn.authservice.user.dto.CreateUserRequest;
import com.lvtn.authservice.user.dto.UserAdminResponse;
import com.lvtn.authservice.user.entity.UserRole;

import java.util.List;

// Nghiệp vụ quản trị tài khoản người dùng (Admin)
public interface UserService {

    List<UserAdminResponse> listUsers(UserRole role);

    UserAdminResponse createUser(CreateUserRequest request);

    // Khóa vĩnh viễn tài khoản, vô hiệu hóa toàn bộ token hiện hành
    void lockUser(Long userId, String reason);

    // Mở khóa tài khoản và cấp lại quyền đăng nhập
    void unlockUser(Long userId);

    // Đặt lại mật khẩu, buộc đổi mật khẩu lần sau đăng nhập
    void resetPassword(Long userId, String newRawPassword);
}
