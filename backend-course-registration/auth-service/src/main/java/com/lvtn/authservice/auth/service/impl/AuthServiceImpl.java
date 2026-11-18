package com.lvtn.authservice.auth.service.impl;

import com.lvtn.authservice.auth.dto.LoginRequest;
import com.lvtn.authservice.auth.dto.LoginResponse;
import com.lvtn.authservice.auth.dto.UserSummaryDto;
import com.lvtn.authservice.auth.entity.LoginAttempt;
import com.lvtn.authservice.auth.entity.RefreshToken;
import com.lvtn.authservice.auth.repository.LoginAttemptRepository;
import com.lvtn.authservice.auth.repository.RefreshTokenRepository;
import com.lvtn.authservice.auth.service.AuthService;
import com.lvtn.authservice.auth.service.JwtService;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserStatus;
import com.lvtn.authservice.user.repository.UserRepository;
import com.lvtn.authservice.user.service.UserCacheService;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

// Cài đặt xử lý đăng nhập, refresh token và chống brute-force
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserCacheService userCacheService;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpirationMs;

    @Value("${security.login.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${security.login.lock-duration-minutes:15}")
    private int lockDurationMinutes;

    // Xử lý đăng nhập, khóa brute-force và cấp token
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public LoginResponse login(LoginRequest request, String ipAddress) {
        String username = request.username().trim();

        // 1. Kiểm tra tồn tại tài khoản
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            recordLoginAttempt(username, null, false, ipAddress);
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        User user = userOpt.get();

        // 2. Kiểm tra tài khoản bị Admin vô hiệu hóa
        if (user.getStatus() == UserStatus.LOCKED) {
            recordLoginAttempt(username, user.getId(), false, ipAddress);
            throw new AppException(ErrorCode.ACCOUNT_DISABLED, "Tài khoản đã bị vô hiệu hóa.");
        }

        // 3. Kiểm tra khóa tạm thời chống brute-force
        if (user.getLockedUntil() != null) {
            if (user.getLockedUntil().isAfter(LocalDateTime.now())) {
                recordLoginAttempt(username, user.getId(), false, ipAddress);
                throw new AppException(ErrorCode.ACCOUNT_LOCKED, "Tài khoản hiện đang tạm khóa. Vui lòng thử lại sau.");
            }
            // Hết thời gian khóa -> tự động mở lại
            user.resetFailedLoginCount();
            userRepository.save(user);
        }

        // 4. Xác thực mật khẩu
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.incrementFailedLoginCount();
            recordLoginAttempt(username, user.getId(), false, ipAddress);

            if (user.getFailedLoginCount() >= maxFailedAttempts) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(lockDurationMinutes));
                userRepository.save(user);
                throw new AppException(ErrorCode.ACCOUNT_LOCKED,
                        "Đăng nhập sai quá " + maxFailedAttempts + " lần. Tài khoản bị tạm khóa " + lockDurationMinutes + " phút.");
            }

            userRepository.save(user);
            int remaining = maxFailedAttempts - user.getFailedLoginCount();
            throw new AppException(ErrorCode.INVALID_CREDENTIALS,
                    "Thông tin đăng nhập không chính xác. Bạn còn " + remaining + " lần thử.");
        }

        // 5. Đăng nhập thành công -> đặt lại bộ đếm sai
        user.resetFailedLoginCount();
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        recordLoginAttempt(username, user.getId(), true, ipAddress);

        // 6. Cấp Access Token và Refresh Token, đồng bộ Redis
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = generateSecureRefreshToken();
        saveRefreshToken(user.getId(), rawRefreshToken);
        userCacheService.syncUserState(user);

        return buildLoginResponse(accessToken, rawRefreshToken, user);
    }

    // Xoay vòng Refresh Token: thu hồi cũ, cấp mới
    @Override
    @Transactional
    public LoginResponse refresh(String rawRefreshToken) {
        String tokenHash = hashSha256(rawRefreshToken);

        // Tìm token theo hash
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new AppException(ErrorCode.REFRESH_TOKEN_INVALID, "Refresh token không hợp lệ."));

        if (!storedToken.isValid()) {
            throw new AppException(ErrorCode.REFRESH_TOKEN_INVALID, "Refresh token đã hết hạn hoặc đã bị thu hồi.");
        }

        // Lấy thông tin user
        User user = userRepository.findById(storedToken.getUserId())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (user.getStatus() == UserStatus.LOCKED) {
            throw new AppException(ErrorCode.ACCOUNT_DISABLED, "Tài khoản đã bị vô hiệu hóa.");
        }

        // Thu hồi token cũ, cấp token mới
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRawRefreshToken = generateSecureRefreshToken();
        saveRefreshToken(user.getId(), newRawRefreshToken);
        userCacheService.syncUserState(user);

        return buildLoginResponse(newAccessToken, newRawRefreshToken, user);
    }

    // Thu hồi Refresh Token khi đăng xuất
    @Override
    @Transactional
    public void logout(String rawRefreshToken) {
        String tokenHash = hashSha256(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    // Ghi nhật ký lần thử đăng nhập
    private void recordLoginAttempt(String username, Long userId, boolean success, String ipAddress) {
        LoginAttempt attempt = LoginAttempt.builder()
                .username(username)
                .userId(userId)
                .success(success)
                .ipAddress(ipAddress)
                .build();
        loginAttemptRepository.save(attempt);
    }

    // Lưu hash SHA-256 của Refresh Token vào cơ sở dữ liệu
    private void saveRefreshToken(Long userId, String rawRefreshToken) {
        String tokenHash = hashSha256(rawRefreshToken);
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(refreshExpirationMs / 1000);

        RefreshToken refreshToken = RefreshToken.builder()
                .userId(userId)
                .tokenHash(tokenHash)
                .expiresAt(expiresAt)
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshToken);
    }

    // Tạo đối tượng LoginResponse từ token và user
    private LoginResponse buildLoginResponse(String accessToken, String rawRefreshToken, User user) {
        UserSummaryDto userSummary = new UserSummaryDto(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getStudentId()
        );
        return LoginResponse.of(
                accessToken,
                rawRefreshToken,
                jwtService.getAccessTokenExpirationSeconds(),
                user.getMustChangePassword(),
                userSummary
        );
    }

    // Sinh chuỗi Refresh Token ngẫu nhiên an toàn
    private String generateSecureRefreshToken() {
        return UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
    }

    // Tính toán mã băm SHA-256
    private String hashSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Không thể mã hóa token.");
        }
    }
}
