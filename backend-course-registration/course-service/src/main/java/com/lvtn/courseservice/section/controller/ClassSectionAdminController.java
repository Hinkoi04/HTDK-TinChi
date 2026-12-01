package com.lvtn.courseservice.section.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.section.dto.*;
import com.lvtn.courseservice.section.service.ClassSectionAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

// API Admin quản lý lớp học phần (tạo/sửa lớp, sĩ số, lịch học) kèm Audit DIRECT và Outbox
@RestController
@RequestMapping("/api/sections/admin")
@RequiredArgsConstructor
public class ClassSectionAdminController {

    private static final String ROLE_ADMIN = "ADMIN";

    private final ClassSectionAdminService classSectionAdminService;

    @PostMapping
    public ResponseEntity<ApiResponse<ClassSectionResponse>> createSection(
            @Valid @RequestBody CreateClassSectionRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-Username", required = false) String usernameHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader
    ) {
        AdminContext ctx = extractAdminContext(userIdHeader, usernameHeader, roleHeader, correlationIdHeader);
        ClassSectionResponse created = classSectionAdminService.createSection(
                request, ctx.userId(), ctx.username(), ctx.correlationId()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo lớp học phần thành công.", created, ctx.correlationId()));
    }

    @PutMapping("/{sectionId}")
    public ResponseEntity<ApiResponse<ClassSectionResponse>> updateSection(
            @PathVariable Long sectionId,
            @Valid @RequestBody UpdateClassSectionRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-Username", required = false) String usernameHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader
    ) {
        AdminContext ctx = extractAdminContext(userIdHeader, usernameHeader, roleHeader, correlationIdHeader);
        ClassSectionResponse updated = classSectionAdminService.updateSection(
                sectionId, request, ctx.userId(), ctx.username(), ctx.correlationId()
        );
        return ResponseEntity.ok(ApiResponse.success("Cập nhật lớp học phần thành công.", updated, ctx.correlationId()));
    }

    @PatchMapping("/{sectionId}/max-seats")
    public ResponseEntity<ApiResponse<ClassSectionResponse>> updateMaxSeats(
            @PathVariable Long sectionId,
            @Valid @RequestBody UpdateMaxSeatsRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-Username", required = false) String usernameHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader
    ) {
        AdminContext ctx = extractAdminContext(userIdHeader, usernameHeader, roleHeader, correlationIdHeader);
        ClassSectionResponse updated = classSectionAdminService.updateMaxSeats(
                sectionId, request, ctx.userId(), ctx.username(), ctx.correlationId()
        );
        return ResponseEntity.ok(ApiResponse.success("Cập nhật sĩ số lớp học phần thành công.", updated, ctx.correlationId()));
    }

    @PutMapping("/{sectionId}/schedules")
    public ResponseEntity<ApiResponse<ClassSectionResponse>> updateSchedules(
            @PathVariable Long sectionId,
            @Valid @RequestBody UpdateSchedulesRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-Username", required = false) String usernameHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader
    ) {
        AdminContext ctx = extractAdminContext(userIdHeader, usernameHeader, roleHeader, correlationIdHeader);
        ClassSectionResponse updated = classSectionAdminService.updateSchedules(
                sectionId, request, ctx.userId(), ctx.username(), ctx.correlationId()
        );
        return ResponseEntity.ok(ApiResponse.success("Cập nhật lịch học thành công.", updated, ctx.correlationId()));
    }

    private AdminContext extractAdminContext(
            String userIdHeader,
            String usernameHeader,
            String roleHeader,
            String correlationIdHeader
    ) {
        if (userIdHeader == null || userIdHeader.isBlank() || usernameHeader == null || usernameHeader.isBlank()) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Thiếu thông tin định danh người dùng từ API Gateway.");
        }
        if (!ROLE_ADMIN.equalsIgnoreCase(roleHeader != null ? roleHeader.trim() : "")) {
            throw new AppException(ErrorCode.FORBIDDEN, "Chỉ Admin mới có quyền quản lý lớp học phần.");
        }

        long userId;
        try {
            userId = Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException e) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "X-User-Id không hợp lệ.");
        }

        String correlationId = (correlationIdHeader != null && !correlationIdHeader.isBlank())
                ? correlationIdHeader.trim()
                : UUID.randomUUID().toString();
        if (correlationId.length() > 36) {
            correlationId = correlationId.substring(0, 36);
        }

        return new AdminContext(userId, usernameHeader.trim(), correlationId);
    }

    private record AdminContext(Long userId, String username, String correlationId) {}
}
