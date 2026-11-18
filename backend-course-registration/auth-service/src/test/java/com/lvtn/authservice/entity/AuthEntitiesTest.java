package com.lvtn.authservice.entity;

import com.lvtn.authservice.auth.entity.LoginAttempt;
import com.lvtn.authservice.auth.entity.PasswordResetToken;
import com.lvtn.authservice.auth.entity.RefreshToken;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
import com.lvtn.authservice.user.entity.UserStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AuthEntitiesTest {

    // Kiểm tra khởi tạo User với các giá trị mặc định
    @Test
    void userDefaultValuesTest() {
        User user = User.builder()
                .username("student1")
                .passwordHash("hashed")
                .fullName("Nguyen Van A")
                .role(UserRole.STUDENT)
                .studentId("SV001")
                .build();

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getFailedLoginCount()).isEqualTo(0);
        assertThat(user.getTokenVersion()).isEqualTo(0);
        assertThat(user.getMustChangePassword()).isTrue();
        assertThat(user.isAccountLocked()).isFalse();
    }

    // Kiểm tra logic khóa tài khoản
    @Test
    void userLockLogicTest() {
        User user = User.builder()
                .username("student1")
                .passwordHash("hashed")
                .fullName("Nguyen Van A")
                .role(UserRole.STUDENT)
                .build();

        // Khóa vĩnh viễn
        user.setStatus(UserStatus.LOCKED);
        assertThat(user.isAccountLocked()).isTrue();

        // Khóa tạm thời
        user.setStatus(UserStatus.ACTIVE);
        user.setLockedUntil(LocalDateTime.now().plusMinutes(15));
        assertThat(user.isAccountLocked()).isTrue();

        // Khóa tạm thời đã hết hạn
        user.setLockedUntil(LocalDateTime.now().minusMinutes(1));
        assertThat(user.isAccountLocked()).isFalse();
    }

    // Kiểm tra tăng/đặt lại số lần đăng nhập sai và xoay token version
    @Test
    void userFailedLoginAndTokenVersionTest() {
        User user = User.builder()
                .username("student1")
                .passwordHash("hashed")
                .fullName("Nguyen Van A")
                .role(UserRole.STUDENT)
                .build();

        user.incrementFailedLoginCount();
        user.incrementFailedLoginCount();
        assertThat(user.getFailedLoginCount()).isEqualTo(2);

        user.resetFailedLoginCount();
        assertThat(user.getFailedLoginCount()).isEqualTo(0);

        user.incrementTokenVersion();
        assertThat(user.getTokenVersion()).isEqualTo(1);
    }

    // Kiểm tra trạng thái và tính hợp lệ của RefreshToken
    @Test
    void refreshTokenValidityTest() {
        RefreshToken validToken = RefreshToken.builder()
                .userId(1L)
                .tokenHash("hash123")
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();

        assertThat(validToken.isExpired()).isFalse();
        assertThat(validToken.isValid()).isTrue();

        // Token bị thu hồi
        validToken.setRevoked(true);
        assertThat(validToken.isValid()).isFalse();

        // Token hết hạn
        RefreshToken expiredToken = RefreshToken.builder()
                .userId(1L)
                .tokenHash("hash456")
                .expiresAt(LocalDateTime.now().minusMinutes(5))
                .build();

        assertThat(expiredToken.isExpired()).isTrue();
        assertThat(expiredToken.isValid()).isFalse();
    }

    // Kiểm tra trạng thái và tính hợp lệ của PasswordResetToken
    @Test
    void passwordResetTokenValidityTest() {
        PasswordResetToken validToken = PasswordResetToken.builder()
                .userId(1L)
                .tokenHash("resetHash123")
                .expiresAt(LocalDateTime.now().plusHours(1))
                .build();

        assertThat(validToken.isExpired()).isFalse();
        assertThat(validToken.isValid()).isTrue();

        // Token đã sử dụng
        validToken.setUsed(true);
        assertThat(validToken.isValid()).isFalse();

        // Token hết hạn
        PasswordResetToken expiredToken = PasswordResetToken.builder()
                .userId(1L)
                .tokenHash("resetHash456")
                .expiresAt(LocalDateTime.now().minusHours(1))
                .build();

        assertThat(expiredToken.isExpired()).isTrue();
        assertThat(expiredToken.isValid()).isFalse();
    }

    // Kiểm tra khởi tạo LoginAttempt
    @Test
    void loginAttemptCreationTest() {
        LoginAttempt attempt = LoginAttempt.builder()
                .username("student1")
                .userId(1L)
                .success(false)
                .ipAddress("192.168.1.100")
                .build();

        assertThat(attempt.getUsername()).isEqualTo("student1");
        assertThat(attempt.getUserId()).isEqualTo(1L);
        assertThat(attempt.getSuccess()).isFalse();
        assertThat(attempt.getIpAddress()).isEqualTo("192.168.1.100");
    }
}
