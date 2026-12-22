package com.lvtn.authservice.user.service.impl;

import com.lvtn.authservice.auth.repository.RefreshTokenRepository;
import com.lvtn.authservice.user.dto.CreateUserRequest;
import com.lvtn.authservice.user.dto.UserAdminResponse;
import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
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
import java.util.List;

// Nghiệp vụ quản trị tài khoản: khóa, mở khóa, đặt lại mật khẩu
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserCacheService userCacheService;

    @Override
    @Transactional(readOnly = true)
    public List<UserAdminResponse> listUsers(UserRole role) {
        List<User> users = role != null ? userRepository.findByRole(role) : userRepository.findAll();
        return users.stream()
                .map(UserAdminResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public UserAdminResponse createUser(CreateUserRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new AppException(ErrorCode.INVALID_STATE, "Tên đăng nhập đã tồn tại.");
        }

        String normalizedStudentId = null;
        if (request.role() == UserRole.STUDENT) {
            if (request.studentId() == null || request.studentId().isBlank()) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Tài khoản sinh viên bắt buộc phải có mã sinh viên.");
            }
            normalizedStudentId = request.studentId().trim();
            if (userRepository.existsByStudentId(normalizedStudentId)) {
                throw new AppException(ErrorCode.INVALID_STATE, "Mã sinh viên đã tồn tại.");
            }
        } else if (request.studentId() != null && !request.studentId().isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Tài khoản ADMIN không được có mã sinh viên.");
        }

        User user = User.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .role(request.role())
                .studentId(normalizedStudentId)
                .status(UserStatus.ACTIVE)
                .mustChangePassword(true)
                .build();

        User saved = userRepository.save(user);
        userCacheService.syncUserState(saved);
        return UserAdminResponse.from(saved);
    }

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
