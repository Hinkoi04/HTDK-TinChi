package com.lvtn.courseservice.audit.service;

// Nghiệp vụ ghi nhận nhật ký thao tác Admin (append-only)
public interface AdminAuditService {

    void recordDirectAction(
            String correlationId,
            Long adminUserId,
            String adminUsername,
            String action,
            String targetType,
            String targetId,
            String reason,
            Object beforeData,
            Object afterData
    );
}
