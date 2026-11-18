package com.lvtn.authservice.auth.dto;

// DTO kết quả đăng nhập thành công
public record LoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        Long expiresIn,
        Boolean mustChangePassword,
        UserSummaryDto user
) {
    public static LoginResponse of(
            String accessToken,
            String refreshToken,
            Long expiresIn,
            Boolean mustChangePassword,
            UserSummaryDto user
    ) {
        return new LoginResponse(accessToken, refreshToken, "Bearer", expiresIn, mustChangePassword, user);
    }
}
