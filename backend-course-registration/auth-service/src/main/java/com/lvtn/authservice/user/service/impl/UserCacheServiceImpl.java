package com.lvtn.authservice.user.service.impl;

import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.service.UserCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.TimeUnit;

// Lưu/xóa trạng thái user trên Redis (hash key: auth:user:{userId})
@Service
@RequiredArgsConstructor
public class UserCacheServiceImpl implements UserCacheService {

    private final StringRedisTemplate redisTemplate;

    @Value("${redis.user-cache.ttl-seconds:3600}")
    private long ttlSeconds;

    // Ghi status, role, tokenVersion vào Redis hash với TTL
    @Override
    public void syncUserState(User user) {
        String key = buildKey(user.getId());
        Map<String, String> fields = Map.of(
                "status", user.getStatus().name(),
                "role", user.getRole().name(),
                "tokenVersion", String.valueOf(user.getTokenVersion())
        );
        redisTemplate.opsForHash().putAll(key, fields);
        redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
    }

    // Xóa cache user khỏi Redis
    @Override
    public void evictUserState(Long userId) {
        redisTemplate.delete(buildKey(userId));
    }

    private String buildKey(Long userId) {
        return "auth:user:" + userId;
    }
}
