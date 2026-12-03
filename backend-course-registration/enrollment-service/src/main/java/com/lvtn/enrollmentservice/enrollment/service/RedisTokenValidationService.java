package com.lvtn.enrollmentservice.enrollment.service;

// Nghiệp vụ kiểm tra trạng thái token trên Redis trước khi tiếp nhận yêu cầu
public interface RedisTokenValidationService {

    void validateActiveSession(Long userId, String expectedRole, Integer expectedTokenVersion);
}
