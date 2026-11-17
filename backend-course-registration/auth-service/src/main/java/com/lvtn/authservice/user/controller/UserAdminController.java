package com.lvtn.authservice.user.controller;

import com.lvtn.authservice.user.dto.ResetPasswordRequest;
import com.lvtn.authservice.user.service.UserService;
import com.lvtn.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Các API Admin quản lý tài khoản người dùng
@RestController
@RequestMapping("/api/auth/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;

    // Khóa vĩnh viễn tài khoản người dùng
    @PostMapping("/{userId}/lock")
    public ResponseEntity<ApiResponse<Void>> lockUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "") String reason
    ) {
        userService.lockUser(userId, reason);
        return ResponseEntity.ok(ApiResponse.success("Tài khoản đã bị khóa.", null, null));
    }

    // Mở khóa tài khoản người dùng
    @PostMapping("/{userId}/unlock")
    public ResponseEntity<ApiResponse<Void>> unlockUser(@PathVariable Long userId) {
        userService.unlockUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Tài khoản đã được mở khóa.", null, null));
    }

    // Đặt lại mật khẩu tài khoản người dùng
    @PostMapping("/{userId}/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @PathVariable Long userId,
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        userService.resetPassword(userId, request.newPassword());
        return ResponseEntity.ok(ApiResponse.success("Mật khẩu đã được đặt lại.", null, null));
    }
}
