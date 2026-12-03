package com.lvtn.enrollmentservice.enrollment.service.impl;

import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.enrollmentservice.enrollment.service.RedisTokenValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

// Kiểm tra status, role, tokenVersion trên Redis hash auth:user:{userId}
@Service
@RequiredArgsConstructor
public class RedisTokenValidationServiceImpl implements RedisTokenValidationService {

    private final StringRedisTemplate redisTemplate;

    @Override
    public void validateActiveSession(Long userId, String expectedRole, Integer expectedTokenVersion) {
        if (userId == null || expectedRole == null || expectedRole.isBlank() || expectedTokenVersion == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Thiếu thông tin xác thực phiên đăng nhập.");
        }

        String key = "auth:user:" + userId;
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        if (entries == null || entries.isEmpty()) {
            throw new AppException(ErrorCode.TOKEN_REVOKED, "Phiên đăng nhập đã hết hạn hoặc bị thu hồi.");
        }

        String cachedStatus = asString(entries.get("status"));
        String cachedRole = asString(entries.get("role"));
        String cachedVersionStr = asString(entries.get("tokenVersion"));

        if (!"ACTIVE".equalsIgnoreCase(cachedStatus)) {
            throw new AppException(ErrorCode.ACCOUNT_DISABLED, "Tài khoản đã bị khóa hoặc vô hiệu hóa.");
        }

        if (cachedRole == null || !cachedRole.equalsIgnoreCase(expectedRole.trim())) {
            throw new AppException(ErrorCode.FORBIDDEN, "Quyền truy cập không khớp với phiên đăng nhập.");
        }

        int cachedVersion;
        try {
            cachedVersion = Integer.parseInt(cachedVersionStr);
        } catch (NumberFormatException e) {
            throw new AppException(ErrorCode.TOKEN_REVOKED, "Phiên đăng nhập không hợp lệ.");
        }

        if (cachedVersion != expectedTokenVersion) {
            throw new AppException(ErrorCode.TOKEN_REVOKED, "Token đã bị thu hồi.");
        }
    }

    private String asString(Object value) {
        return value != null ? String.valueOf(value) : null;
    }
}
