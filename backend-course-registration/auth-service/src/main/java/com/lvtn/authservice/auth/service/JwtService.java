package com.lvtn.authservice.auth.service;

import com.lvtn.authservice.user.entity.User;
import io.jsonwebtoken.Claims;

// Quản lý tạo và xác thực JSON Web Token
public interface JwtService {

    // Tạo access token ngắn hạn chứa claims người dùng
    String generateAccessToken(User user);

    // Trích xuất toàn bộ claims từ token
    Claims extractAllClaims(String token);

    // Thời gian sống của access token tính theo giây
    long getAccessTokenExpirationSeconds();
}
