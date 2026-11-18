package com.lvtn.authservice.user.service;

import com.lvtn.authservice.auth.repository.RefreshTokenRepository;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
import com.lvtn.authservice.user.entity.UserStatus;
import com.lvtn.authservice.user.repository.UserRepository;
import com.lvtn.authservice.user.service.impl.UserServiceImpl;
import com.lvtn.common.exception.AppException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Unit test cho nghiệp vụ Admin quản trị tài khoản
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Mock private UserCacheService userCacheService;

    @InjectMocks private UserServiceImpl userService;

    // Tạo User hợp lệ dùng trong test
    private User activeUser() {
        return User.builder()
                .id(1L)
                .username("user01")
                .passwordHash("hash")
                .fullName("Test User")
                .role(UserRole.STUDENT)
                .status(UserStatus.ACTIVE)
                .tokenVersion(0)
                .failedLoginCount(0)
                .mustChangePassword(false)
                .build();
    }

    @Test
    void lockUser_setsLockedStatusAndRevokesTokens() {
        User user = activeUser();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.lockUser(1L, "vi phạm");

        assertThat(user.getStatus()).isEqualTo(UserStatus.LOCKED);
        assertThat(user.getTokenVersion()).isEqualTo(1);
        verify(userRepository).save(user);
        verify(refreshTokenRepository).revokeAllByUserId(1L);
        verify(userCacheService).evictUserState(1L);
    }

    @Test
    void unlockUser_setsActiveStatusAndSyncsCache() {
        User user = activeUser();
        user.setStatus(UserStatus.LOCKED);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.unlockUser(1L);

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getTokenVersion()).isEqualTo(1);
        verify(userRepository).save(user);
        verify(refreshTokenRepository).revokeAllByUserId(1L);
        verify(userCacheService).syncUserState(user);
    }

    @Test
    void resetPassword_encodesPasswordAndRevokesTokens() {
        User user = activeUser();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newPass123")).thenReturn("encoded_hash");

        userService.resetPassword(1L, "newPass123");

        assertThat(user.getPasswordHash()).isEqualTo("encoded_hash");
        assertThat(user.getMustChangePassword()).isTrue();
        assertThat(user.getTokenVersion()).isEqualTo(1);
        verify(refreshTokenRepository).revokeAllByUserId(1L);
        verify(userCacheService).syncUserState(user);
    }

    @Test
    void lockUser_userNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.lockUser(99L, ""))
                .isInstanceOf(AppException.class);
    }
}
