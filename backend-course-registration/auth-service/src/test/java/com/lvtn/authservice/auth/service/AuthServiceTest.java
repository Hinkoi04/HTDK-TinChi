package com.lvtn.authservice.auth.service;

import com.lvtn.authservice.auth.dto.LoginRequest;
import com.lvtn.authservice.auth.dto.LoginResponse;
import com.lvtn.authservice.auth.entity.LoginAttempt;
import com.lvtn.authservice.auth.entity.RefreshToken;
import com.lvtn.authservice.auth.repository.LoginAttemptRepository;
import com.lvtn.authservice.auth.repository.RefreshTokenRepository;
import com.lvtn.authservice.auth.service.impl.AuthServiceImpl;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
import com.lvtn.authservice.user.entity.UserStatus;
import com.lvtn.authservice.user.repository.UserRepository;
import com.lvtn.authservice.user.service.UserCacheService;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private LoginAttemptRepository loginAttemptRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserCacheService userCacheService;

    @InjectMocks
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshExpirationMs", 604800000L);
        ReflectionTestUtils.setField(authService, "maxFailedAttempts", 5);
        ReflectionTestUtils.setField(authService, "lockDurationMinutes", 15);
    }

    // Đăng nhập thất bại khi tài khoản không tồn tại
    @Test
    void loginUserNotFoundTest() {
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        LoginRequest request = new LoginRequest("unknown", "password123");
        assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS));

        verify(loginAttemptRepository, times(1)).save(any(LoginAttempt.class));
    }

    // Đăng nhập thất bại khi tài khoản bị Admin vô hiệu hóa
    @Test
    void loginUserDisabledByAdminTest() {
        User user = User.builder()
                .id(1L)
                .username("student1")
                .status(UserStatus.LOCKED)
                .build();
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest("student1", "pass123");
        assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_DISABLED));
    }

    // Đăng nhập thất bại khi tài khoản đang trong thời gian tạm khóa
    @Test
    void loginUserTemporarilyLockedTest() {
        User user = User.builder()
                .id(1L)
                .username("student1")
                .status(UserStatus.ACTIVE)
                .lockedUntil(LocalDateTime.now().plusMinutes(10))
                .build();
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest("student1", "pass123");
        assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_LOCKED));
    }

    // Đăng nhập sai mật khẩu và bị khóa sau 5 lần thử
    @Test
    void loginPasswordIncorrectAndAutoLockTest() {
        User user = User.builder()
                .id(1L)
                .username("student1")
                .passwordHash("hashed_pwd")
                .status(UserStatus.ACTIVE)
                .failedLoginCount(4)
                .build();
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong_pwd", "hashed_pwd")).thenReturn(false);

        LoginRequest request = new LoginRequest("student1", "wrong_pwd");
        assertThatThrownBy(() -> authService.login(request, "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_LOCKED));

        assertThat(user.getFailedLoginCount()).isEqualTo(5);
        assertThat(user.getLockedUntil()).isNotNull();
        assertThat(user.getLockedUntil()).isAfter(LocalDateTime.now());
        verify(userRepository, times(1)).save(user);
    }

    // Đăng nhập thành công và cấp Access Token cùng Refresh Token
    @Test
    void loginSuccessTest() {
        User user = User.builder()
                .id(1L)
                .username("student1")
                .fullName("Nguyen Van A")
                .role(UserRole.STUDENT)
                .studentId("SV001")
                .passwordHash("correct_hash")
                .status(UserStatus.ACTIVE)
                .failedLoginCount(2)
                .tokenVersion(0)
                .mustChangePassword(false)
                .build();

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct_pwd", "correct_hash")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("mock.jwt.token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        LoginRequest request = new LoginRequest("student1", "correct_pwd");
        LoginResponse response = authService.login(request, "192.168.1.1");

        assertThat(response).isNotNull();
        assertThat(response.accessToken()).isEqualTo("mock.jwt.token");
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.expiresIn()).isEqualTo(900L);
        assertThat(response.user().username()).isEqualTo("student1");

        // Đảm bảo số lần đăng nhập sai được đặt lại về 0
        assertThat(user.getFailedLoginCount()).isEqualTo(0);
        assertThat(user.getLastLoginAt()).isNotNull();

        // Kiểm tra lưu RefreshToken vào cơ sở dữ liệu
        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        assertThat(tokenCaptor.getValue().getUserId()).isEqualTo(1L);
        assertThat(tokenCaptor.getValue().getTokenHash()).hasSize(64);
        assertThat(tokenCaptor.getValue().getRevoked()).isFalse();
    }
}
