package com.lvtn.common.api;

import java.time.Instant;
import java.util.Objects;

public record ApiResponse<T>(
        String code,
        String message,
        T data,
        Instant timestamp,
        String correlationId
) {
    public ApiResponse {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(message, "message must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
    }

    public static <T> ApiResponse<T> success(String message, T data, String correlationId) {
        return new ApiResponse<>("SUCCESS", message, data, Instant.now(), correlationId);
    }

    public static ApiResponse<Void> error(String code, String message, String correlationId) {
        return new ApiResponse<>(code, message, null, Instant.now(), correlationId);
    }
}
