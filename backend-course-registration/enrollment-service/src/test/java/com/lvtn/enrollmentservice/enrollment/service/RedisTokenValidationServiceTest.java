package com.lvtn.enrollmentservice.enrollment.service;

import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.enrollmentservice.enrollment.service.impl.RedisTokenValidationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisTokenValidationServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @InjectMocks
    private RedisTokenValidationServiceImpl validationService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
    }

    @Test
    void validateActiveSession_valid_passes() {
        when(hashOperations.entries("auth:user:2")).thenReturn(Map.of(
                "status", "ACTIVE",
                "role", "STUDENT",
                "tokenVersion", "0"
        ));

        assertThatCode(() -> validationService.validateActiveSession(2L, "STUDENT", 0))
                .doesNotThrowAnyException();
    }

    @Test
    void validateActiveSession_missingKey_throwsTokenRevoked() {
        when(hashOperations.entries("auth:user:2")).thenReturn(Map.of());

        assertThatThrownBy(() -> validationService.validateActiveSession(2L, "STUDENT", 0))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.TOKEN_REVOKED);
    }

    @Test
    void validateActiveSession_lockedAccount_throwsAccountDisabled() {
        when(hashOperations.entries("auth:user:2")).thenReturn(Map.of(
                "status", "LOCKED",
                "role", "STUDENT",
                "tokenVersion", "0"
        ));

        assertThatThrownBy(() -> validationService.validateActiveSession(2L, "STUDENT", 0))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.ACCOUNT_DISABLED);
    }

    @Test
    void validateActiveSession_mismatchedTokenVersion_throwsTokenRevoked() {
        when(hashOperations.entries("auth:user:2")).thenReturn(Map.of(
                "status", "ACTIVE",
                "role", "STUDENT",
                "tokenVersion", "2"
        ));

        assertThatThrownBy(() -> validationService.validateActiveSession(2L, "STUDENT", 1))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.TOKEN_REVOKED);
    }

    @Test
    void validateActiveSession_mismatchedRole_throwsForbidden() {
        when(hashOperations.entries("auth:user:2")).thenReturn(Map.of(
                "status", "ACTIVE",
                "role", "STUDENT",
                "tokenVersion", "0"
        ));

        assertThatThrownBy(() -> validationService.validateActiveSession(2L, "ADMIN", 0))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }
}
