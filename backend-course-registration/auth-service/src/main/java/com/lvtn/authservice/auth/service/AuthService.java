package com.lvtn.authservice.auth.service;

import com.lvtn.authservice.auth.dto.LoginRequest;
import com.lvtn.authservice.auth.dto.LoginResponse;

// Xử lý nghiệp vụ xác thực và cấp token
public interface AuthService {

    // Xác thực đăng nhập, kiểm tra khóa và cấp token
    LoginResponse login(LoginRequest request, String ipAddress);

    // Xoay vòng Refresh Token, trả về cặp token mới
    LoginResponse refresh(String rawRefreshToken);

    // Thu hồi Refresh Token khi người dùng đăng xuất
    void logout(String rawRefreshToken);
}
