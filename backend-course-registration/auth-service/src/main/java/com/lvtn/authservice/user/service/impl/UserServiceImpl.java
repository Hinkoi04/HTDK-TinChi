package com.lvtn.authservice.user.service.impl;

import com.lvtn.authservice.auth.repository.RefreshTokenRepository;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserStatus;
import com.lvtn.authservice.user.repository.UserRepository;
import com.lvtn.authservice.user.service.UserCacheService;
import com.lvtn.authservice.user.service.UserService;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

// Nghiệp vụ quản trị tài khoản: khóa, mở khóa, đặt lại mật khẩu
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserCacheService userCacheService;

    // Khóa vĩnh viễn tài khoản, vô hiệu hóa toàn bộ token
    @Override
    @Transactional
    public void lockUser(Long userId, String reason) {
        User user = findUserOrThrow(userId);
        user.setStatus(UserStatus.LOCKED);
        user.incrementTokenVersion();
        userRepository.save(user);

        refreshTokenRepository.revokeAllByUserId(userId);
        userCacheService.evictUserState(userId);
    }

    // Mở khóa tài khoản, phát hành lại trạng thái Redis
    @Override
    @Transactional
    public void unlockUser(Long userId) {
        User user = findUserOrThrow(userId);
        user.setStatus(UserStatus.ACTIVE);
        user.resetFailedLoginCount();
        user.incrementTokenVersion();
        userRepository.save(user);

        refreshTokenRepository.revokeAllByUserId(userId);
        userCacheService.syncUserState(user);
    }

    // Đặt lại mật khẩu, buộc đổi mật khẩu và vô hiệu hóa token cũ
    @Override
    @Transactional
    public void resetPassword(Long userId, String newRawPassword) {
        User user = findUserOrThrow(userId);
        user.setPasswordHash(passwordEncoder.encode(newRawPassword));
        user.setMustChangePassword(true);
        user.setPasswordChangedAt(Instant.now());
        user.incrementTokenVersion();
        userRepository.save(user);

        refreshTokenRepository.revokeAllByUserId(userId);
        userCacheService.syncUserState(user);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }
}
