package com.lvtn.courseservice.audit.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.audit.entity.AdminAuditLog;
import com.lvtn.courseservice.audit.repository.AdminAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// API Admin tra cứu nhật ký audit danh mục (chỉ đọc SELECT)
@RestController
@RequestMapping("/api/courses/admin/audit-logs")
@RequiredArgsConstructor
public class AdminAuditController {

    private final AdminAuditLogRepository adminAuditLogRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AdminAuditLog>>> getRecentAuditLogs(
            @RequestParam(defaultValue = "50") int limit,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        if (!"ADMIN".equalsIgnoreCase(roleHeader != null ? roleHeader.trim() : "")) {
            throw new AppException(ErrorCode.FORBIDDEN, "Chỉ Admin mới có quyền xem nhật ký Audit.");
        }
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        List<AdminAuditLog> logs = adminAuditLogRepository
                .findAll(PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent();
        return ResponseEntity.ok(ApiResponse.success("Lấy nhật ký Audit thành công.", logs, cid));
    }
}
