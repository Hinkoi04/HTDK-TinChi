package com.lvtn.enrollmentservice.enrollment.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentAcceptedResponse;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentRequestDto;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentStatusResponse;
import com.lvtn.enrollmentservice.enrollment.service.EnrollmentIntakeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

// Intake API tiếp nhận yêu cầu đăng ký/hủy học phần và tra cứu trạng thái
@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentIntakeController {

    private final EnrollmentIntakeService enrollmentIntakeService;

    @PostMapping
    public ResponseEntity<ApiResponse<EnrollmentAcceptedResponse>> enroll(
            @Valid @RequestBody EnrollmentRequestDto request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-Username", required = false) String usernameHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Student-Id", required = false) String studentIdHeader,
            @RequestHeader(value = "X-Token-Version", required = false) String tokenVersionHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader
    ) {
        CallerContext ctx = extractCallerContext(userIdHeader, usernameHeader, roleHeader, studentIdHeader, tokenVersionHeader, correlationIdHeader);
        EnrollmentAcceptedResponse accepted = enrollmentIntakeService.submitEnroll(
                request, ctx.userId(), ctx.username(), ctx.role(), ctx.studentId(), ctx.tokenVersion()
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success("Đã tiếp nhận yêu cầu đăng ký học phần.", accepted, ctx.correlationId()));
    }

    @DeleteMapping("/{sectionId}")
    public ResponseEntity<ApiResponse<EnrollmentAcceptedResponse>> cancel(
            @PathVariable Long sectionId,
            @RequestParam String semesterCode,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String reason,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-Username", required = false) String usernameHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Student-Id", required = false) String studentIdHeader,
            @RequestHeader(value = "X-Token-Version", required = false) String tokenVersionHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader
    ) {
        CallerContext ctx = extractCallerContext(userIdHeader, usernameHeader, roleHeader, studentIdHeader, tokenVersionHeader, correlationIdHeader);
        EnrollmentAcceptedResponse accepted = enrollmentIntakeService.submitCancel(
                sectionId, semesterCode, studentId, reason,
                ctx.userId(), ctx.username(), ctx.role(), ctx.studentId(), ctx.tokenVersion()
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success("Đã tiếp nhận yêu cầu hủy học phần.", accepted, ctx.correlationId()));
    }

    @GetMapping("/status/{requestId}")
    public ResponseEntity<ApiResponse<EnrollmentStatusResponse>> getStatus(
            @PathVariable String requestId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-Username", required = false) String usernameHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Student-Id", required = false) String studentIdHeader,
            @RequestHeader(value = "X-Token-Version", required = false) String tokenVersionHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationIdHeader
    ) {
        CallerContext ctx = extractCallerContext(userIdHeader, usernameHeader, roleHeader, studentIdHeader, tokenVersionHeader, correlationIdHeader);
        EnrollmentStatusResponse status = enrollmentIntakeService.getStatus(
                requestId, ctx.userId(), ctx.role(), ctx.studentId(), ctx.tokenVersion()
        );
        return ResponseEntity.ok(ApiResponse.success("Lấy trạng thái yêu cầu thành công.", status, ctx.correlationId()));
    }

    private CallerContext extractCallerContext(
            String userIdHeader,
            String usernameHeader,
            String roleHeader,
            String studentIdHeader,
            String tokenVersionHeader,
            String correlationIdHeader
    ) {
        if (userIdHeader == null || userIdHeader.isBlank()
                || roleHeader == null || roleHeader.isBlank()
                || tokenVersionHeader == null || tokenVersionHeader.isBlank()) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Thiếu thông tin xác thực từ API Gateway.");
        }

        long userId;
        int tokenVersion;
        try {
            userId = Long.parseLong(userIdHeader.trim());
            tokenVersion = Integer.parseInt(tokenVersionHeader.trim());
        } catch (NumberFormatException e) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Header xác thực không hợp lệ.");
        }

        String correlationId = (correlationIdHeader != null && !correlationIdHeader.isBlank())
                ? correlationIdHeader.trim()
                : UUID.randomUUID().toString();

        return new CallerContext(
                userId,
                usernameHeader != null && !usernameHeader.isBlank() ? usernameHeader.trim() : null,
                roleHeader.trim(),
                studentIdHeader != null ? studentIdHeader.trim() : null,
                tokenVersion,
                correlationId
        );
    }

    private record CallerContext(
            Long userId,
            String username,
            String role,
            String studentId,
            Integer tokenVersion,
            String correlationId
    ) {}
}
