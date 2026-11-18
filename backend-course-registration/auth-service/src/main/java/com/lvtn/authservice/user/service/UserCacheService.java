package com.lvtn.authservice.user.service;

import com.lvtn.authservice.user.entity.User;

// Đồng bộ trạng thái user lên Redis để các service khác kiểm tra nhanh
public interface UserCacheService {

    // Lưu status, role, tokenVersion của user lên Redis
    void syncUserState(User user);

    // Xóa cache của user khi cần thiết
    void evictUserState(Long userId);
}
