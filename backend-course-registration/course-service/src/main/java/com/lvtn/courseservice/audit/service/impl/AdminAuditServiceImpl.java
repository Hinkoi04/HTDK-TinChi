package com.lvtn.courseservice.audit.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.audit.entity.AdminAuditLog;
import com.lvtn.courseservice.audit.entity.AuditPhase;
import com.lvtn.courseservice.audit.repository.AdminAuditLogRepository;
import com.lvtn.courseservice.audit.service.AdminAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Cài đặt ghi nhận nhật ký thao tác Admin (chỉ INSERT, không UPDATE/DELETE)
@Service
@RequiredArgsConstructor
public class AdminAuditServiceImpl implements AdminAuditService {

    private final AdminAuditLogRepository adminAuditLogRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordDirectAction(
            String correlationId,
            Long adminUserId,
            String adminUsername,
            String action,
            String targetType,
            String targetId,
            String reason,
            Object beforeData,
            Object afterData
    ) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Lý do thao tác không được để trống.");
        }

        AdminAuditLog log = AdminAuditLog.builder()
                .correlationId(correlationId)
                .phase(AuditPhase.DIRECT)
                .adminUserId(adminUserId)
                .adminUsername(adminUsername)
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .reason(reason.trim())
                .beforeData(toJsonOrNull(beforeData))
                .afterData(toJsonOrNull(afterData))
                .build();

        adminAuditLogRepository.save(log);
    }

    private String toJsonOrNull(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể tuần tự hóa dữ liệu audit sang JSON.", e);
        }
    }
}
