package com.lvtn.authservice.user.service;

// Nghiệp vụ quản trị tài khoản người dùng (Admin)
public interface UserService {

    // Khóa vĩnh viễn tài khoản, vô hiệu hóa toàn bộ token hiện hành
    void lockUser(Long userId, String reason);

    // Mở khóa tài khoản và cấp lại quyền đăng nhập
    void unlockUser(Long userId);

    // Đặt lại mật khẩu, buộc đổi mật khẩu lần sau đăng nhập
    void resetPassword(Long userId, String newRawPassword);
}
