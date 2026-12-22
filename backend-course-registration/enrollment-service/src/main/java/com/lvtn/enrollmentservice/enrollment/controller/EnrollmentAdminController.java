package com.lvtn.enrollmentservice.enrollment.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.enrollmentservice.audit.entity.AdminAuditLog;
import com.lvtn.enrollmentservice.audit.repository.AdminAuditLogRepository;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessage;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessageStatus;
import com.lvtn.enrollmentservice.dlq.repository.FailedMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// API Admin quản lý DLQ (failed_messages) và tra cứu Audit đăng ký tín chỉ
@RestController
@RequestMapping("/api/enrollments/admin")
@RequiredArgsConstructor
public class EnrollmentAdminController {

    private final FailedMessageRepository failedMessageRepository;
    private final AdminAuditLogRepository adminAuditLogRepository;

    @GetMapping("/dlq")
    public ResponseEntity<ApiResponse<List<FailedMessage>>> listDlq(
            @RequestParam(required = false) FailedMessageStatus status,
            @RequestParam(defaultValue = "50") int limit,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        assertAdmin(roleHeader);
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        String cid = resolveCid(correlationId);
        List<FailedMessage> items = status != null
                ? failedMessageRepository.findByStatusOrderByIdAsc(status, PageRequest.of(0, safeLimit))
                : failedMessageRepository.findAll(PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.DESC, "id"))).getContent();
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách DLQ thành công.", items, cid));
    }

    @PostMapping("/dlq/{id}/resolve")
    public ResponseEntity<ApiResponse<FailedMessage>> resolveDlq(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        assertAdmin(roleHeader);
        Long adminUserId = parseUserId(userIdHeader);
        FailedMessage msg = failedMessageRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy bản ghi DLQ."));
        msg.setStatus(FailedMessageStatus.RESOLVED);
        msg.setResolvedByUserId(adminUserId);
        msg.setResolvedAt(Instant.now());
        return ResponseEntity.ok(ApiResponse.success("Đã đánh dấu xử lý DLQ.", failedMessageRepository.save(msg), resolveCid(correlationId)));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AdminAuditLog>>> listAuditLogs(
            @RequestParam(defaultValue = "50") int limit,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        assertAdmin(roleHeader);
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        List<AdminAuditLog> logs = adminAuditLogRepository
                .findAll(PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent();
        return ResponseEntity.ok(ApiResponse.success("Lấy nhật ký Audit đăng ký thành công.", logs, resolveCid(correlationId)));
    }

    private void assertAdmin(String roleHeader) {
        if (!"ADMIN".equalsIgnoreCase(roleHeader != null ? roleHeader.trim() : "")) {
            throw new AppException(ErrorCode.FORBIDDEN, "Chỉ Admin mới có quyền truy cập.");
        }
    }

    private Long parseUserId(String userIdHeader) {
        try {
            return Long.parseLong(userIdHeader != null ? userIdHeader.trim() : "");
        } catch (NumberFormatException e) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Thiếu X-User-Id hợp lệ.");
        }
    }

    private String resolveCid(String correlationId) {
        return (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
    }
}
