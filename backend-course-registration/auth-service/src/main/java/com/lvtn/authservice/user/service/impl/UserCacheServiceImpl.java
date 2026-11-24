package com.lvtn.authservice.user.service.impl;

import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.service.UserCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.TimeUnit;

// Lưu/xóa trạng thái user trên Redis (hash key: auth:user:{userId})
@Slf4j
@Service
@RequiredArgsConstructor
public class UserCacheServiceImpl implements UserCacheService {

    private final StringRedisTemplate redisTemplate;

    @Value("${redis.user-cache.ttl-seconds:3600}")
    private long ttlSeconds;

    // Ghi status, role, tokenVersion vào Redis hash với TTL (an toàn khi Redis tạm ngắt kết nối)
    @Override
    public void syncUserState(User user) {
        try {
            String key = buildKey(user.getId());
            Map<String, String> fields = Map.of(
                    "status", user.getStatus().name(),
                    "role", user.getRole().name(),
                    "tokenVersion", String.valueOf(user.getTokenVersion())
            );
            redisTemplate.opsForHash().putAll(key, fields);
            redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Không thể đồng bộ trạng thái user {} lên Redis (Redis chưa bật hoặc mất kết nối): {}", user.getId(), e.getMessage());
        }
    }

    // Xóa cache user khỏi Redis (an toàn khi Redis tạm ngắt kết nối)
    @Override
    public void evictUserState(Long userId) {
        try {
            redisTemplate.delete(buildKey(userId));
        } catch (Exception e) {
            log.warn("Không thể xóa cache user {} trên Redis: {}", userId, e.getMessage());
        }
    }

    private String buildKey(Long userId) {
        return "auth:user:" + userId;
    }
}
