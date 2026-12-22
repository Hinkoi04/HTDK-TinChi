package com.lvtn.authservice.user.controller;

import com.lvtn.authservice.user.dto.CreateUserRequest;
import com.lvtn.authservice.user.dto.ResetPasswordRequest;
import com.lvtn.authservice.user.dto.UserAdminResponse;
import com.lvtn.authservice.user.entity.UserRole;
import com.lvtn.authservice.user.service.UserService;
import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Các API Admin quản lý tài khoản người dùng
@RestController
@RequestMapping("/api/auth/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserAdminResponse>>> listUsers(
            @RequestParam(required = false) UserRole role,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader
    ) {
        assertAdminRole(roleHeader);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách tài khoản thành công.", userService.listUsers(role), null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserAdminResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader
    ) {
        assertAdminRole(roleHeader);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo tài khoản thành công.", userService.createUser(request), null));
    }

    private void assertAdminRole(String roleHeader) {
        if (!"ADMIN".equalsIgnoreCase(roleHeader != null ? roleHeader.trim() : "")) {
            throw new AppException(ErrorCode.FORBIDDEN, "Chỉ Admin mới có quyền quản lý tài khoản.");
        }
    }

    // Khóa vĩnh viễn tài khoản người dùng
    @PostMapping("/{userId}/lock")
    public ResponseEntity<ApiResponse<Void>> lockUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "") String reason,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader
    ) {
        assertAdminRole(roleHeader);
        if (reason == null || reason.trim().isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Lý do khóa tài khoản không được để trống.");
        }
        userService.lockUser(userId, reason);
        return ResponseEntity.ok(ApiResponse.success("Tài khoản đã bị khóa.", null, null));
    }

    // Mở khóa tài khoản người dùng
    @PostMapping("/{userId}/unlock")
    public ResponseEntity<ApiResponse<Void>> unlockUser(
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader
    ) {
        assertAdminRole(roleHeader);
        userService.unlockUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Tài khoản đã được mở khóa.", null, null));
    }

    // Đặt lại mật khẩu tài khoản người dùng
    @PostMapping("/{userId}/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @PathVariable Long userId,
            @Valid @RequestBody ResetPasswordRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader
    ) {
        assertAdminRole(roleHeader);
        userService.resetPassword(userId, request.newPassword());
        return ResponseEntity.ok(ApiResponse.success("Mật khẩu đã được đặt lại.", null, null));
    }
}
