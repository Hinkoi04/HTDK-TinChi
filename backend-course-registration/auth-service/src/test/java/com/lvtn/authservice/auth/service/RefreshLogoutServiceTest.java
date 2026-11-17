package com.lvtn.authservice.auth.service;

import com.lvtn.authservice.auth.entity.RefreshToken;
import com.lvtn.authservice.auth.repository.RefreshTokenRepository;
import com.lvtn.authservice.auth.service.impl.AuthServiceImpl;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
import com.lvtn.authservice.user.entity.UserStatus;
import com.lvtn.authservice.user.repository.UserRepository;
import com.lvtn.authservice.user.service.UserCacheService;
import com.lvtn.common.exception.AppException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Unit test cho nghiệp vụ refresh và logout token
@ExtendWith(MockitoExtension.class)
class RefreshLogoutServiceTest {

    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private UserRepository userRepository;
    @Mock private JwtService jwtService;
    @Mock private UserCacheService userCacheService;
    @Mock private com.lvtn.authservice.auth.repository.LoginAttemptRepository loginAttemptRepository;
    @Mock private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @InjectMocks private AuthServiceImpl authService;

    // Tạo RefreshToken hợp lệ dùng trong test
    private RefreshToken validToken(Long userId) {
        return RefreshToken.builder()
                .id(1L)
                .userId(userId)
                .tokenHash("somehash")
                .expiresAt(LocalDateTime.now().plusDays(7))
                .revoked(false)
                .build();
    }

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
                .mustChangePassword(false)
                .build();
    }

    @Test
    void refresh_validToken_returnsNewTokenPair() {
        User user = activeUser();
        RefreshToken stored = validToken(user.getId());

        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("new.access.token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        // Dùng raw token 64 ký tự hợp lệ
        String raw = "a".repeat(64);
        var response = authService.refresh(raw);

        assertThat(response).isNotNull();
        assertThat(response.accessToken()).isEqualTo("new.access.token");
        verify(refreshTokenRepository).save(argThat(t -> Boolean.TRUE.equals(t.getRevoked())));
        verify(userCacheService).syncUserState(user);
    }

    @Test
    void refresh_revokedToken_throwsException() {
        RefreshToken revoked = validToken(1L);
        revoked.setRevoked(true);

        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> authService.refresh("a".repeat(64)))
                .isInstanceOf(AppException.class);
    }

    @Test
    void refresh_tokenNotFound_throwsException() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh("a".repeat(64)))
                .isInstanceOf(AppException.class);
    }

    @Test
    void logout_validToken_revokesToken() {
        RefreshToken stored = validToken(1L);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        authService.logout("a".repeat(64));

        verify(refreshTokenRepository).save(argThat(t -> Boolean.TRUE.equals(t.getRevoked())));
    }

    @Test
    void logout_tokenNotFound_doesNothing() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatCode(() -> authService.logout("a".repeat(64))).doesNotThrowAnyException();
        verify(refreshTokenRepository, never()).save(any());
    }
}
