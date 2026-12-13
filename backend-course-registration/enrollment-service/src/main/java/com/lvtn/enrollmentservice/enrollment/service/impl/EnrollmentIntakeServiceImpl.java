package com.lvtn.enrollmentservice.enrollment.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.EnrollmentActionType;
import com.lvtn.common.event.EnrollmentCommandEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.common.event.RequestSource;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.enrollmentservice.audit.entity.AdminAuditLog;
import com.lvtn.enrollmentservice.audit.entity.AuditPhase;
import com.lvtn.enrollmentservice.audit.repository.AdminAuditLogRepository;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentAcceptedResponse;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentRequestDto;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentStatusResponse;
import com.lvtn.enrollmentservice.enrollment.entity.EnrollmentRequest;
import com.lvtn.enrollmentservice.enrollment.repository.EnrollmentRequestRepository;
import com.lvtn.enrollmentservice.enrollment.service.EnrollmentIntakeService;
import com.lvtn.enrollmentservice.enrollment.service.RedisTokenValidationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

// Cài đặt Intake API: không ghi DB, kiểm tra Redis token, SET NX chống double-click và bắn Kafka
@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentIntakeServiceImpl implements EnrollmentIntakeService {

    private static final String STATUS_PENDING = "PENDING";

    private final RedisTokenValidationService tokenValidationService;
    private final StringRedisTemplate redisTemplate;
    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final EnrollmentRequestRepository enrollmentRequestRepository;
    private final AdminAuditLogRepository adminAuditLogRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Value("${enrollment.intake.dedup-ttl-seconds:10}")
    private long dedupTtlSeconds;

    @Value("${enrollment.intake.status-ttl-seconds:600}")
    private long statusTtlSeconds;

    @Value("${enrollment.intake.kafka-send-timeout-seconds:10}")
    private long kafkaSendTimeoutSeconds;

    @Override
    public EnrollmentAcceptedResponse submitEnroll(
            EnrollmentRequestDto request,
            Long actorUserId,
            String actorUsername,
            String actorRole,
            String actorStudentId,
            Integer tokenVersion
    ) {
        return submitCommand(
                request.classSectionId(),
                request.semesterCode(),
                EnrollmentActionType.ENROLL,
                request.studentId(),
                Boolean.TRUE.equals(request.overridePrereq()),
                Boolean.TRUE.equals(request.overrideSchedule()),
                request.reason(),
                actorUserId,
                actorUsername,
                actorRole,
                actorStudentId,
                tokenVersion
        );
    }

    @Override
    public EnrollmentAcceptedResponse submitCancel(
            Long sectionId,
            String semesterCode,
            String targetStudentId,
            String reason,
            Long actorUserId,
            String actorUsername,
            String actorRole,
            String actorStudentId,
            Integer tokenVersion
    ) {
        return submitCommand(
                sectionId,
                semesterCode,
                EnrollmentActionType.CANCEL,
                targetStudentId,
                false,
                false,
                reason,
                actorUserId,
                actorUsername,
                actorRole,
                actorStudentId,
                tokenVersion
        );
    }

    @Override
    public EnrollmentStatusResponse getStatus(
            String requestId,
            Long actorUserId,
            String actorRole,
            String actorStudentId,
            Integer tokenVersion
    ) {
        tokenValidationService.validateActiveSession(actorUserId, actorRole, tokenVersion);

        String statusKey = buildStatusKey(requestId);
        String cachedJson = redisTemplate.opsForValue().get(statusKey);
        if (cachedJson != null && !cachedJson.isBlank()) {
            EnrollmentStatusResponse statusResponse = deserializeStatus(cachedJson);
            assertOwnership(statusResponse.studentId(), actorRole, actorStudentId);
            return statusResponse;
        }

        EnrollmentRequest persisted = enrollmentRequestRepository.findByRequestId(requestId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy yêu cầu đăng ký."));
        assertOwnership(persisted.getStudentId(), actorRole, actorStudentId);

        return new EnrollmentStatusResponse(
                persisted.getRequestId(),
                persisted.getStudentId(),
                persisted.getClassSectionId(),
                persisted.getSemesterCode(),
                persisted.getStatus().name(),
                persisted.getFailureCode(),
                persisted.getFailureReason(),
                persisted.getProcessedAt() != null ? persisted.getProcessedAt() : persisted.getCreatedAt()
        );
    }

    private EnrollmentAcceptedResponse submitCommand(
            Long sectionId,
            String semesterCode,
            EnrollmentActionType actionType,
            String requestedStudentId,
            boolean overridePrereq,
            boolean overrideSchedule,
            String reason,
            Long actorUserId,
            String actorUsername,
            String actorRole,
            String actorStudentId,
            Integer tokenVersion
    ) {
        tokenValidationService.validateActiveSession(actorUserId, actorRole, tokenVersion);

        if (sectionId == null || semesterCode == null || semesterCode.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Mã lớp học phần và mã học kỳ không được để trống.");
        }

        RequestSource source = resolveSource(actorRole);
        String effectiveStudentId = resolveStudentId(source, requestedStudentId, actorStudentId);
        String normalizedSemester = semesterCode.trim();

        if (source == RequestSource.STUDENT && (overridePrereq || overrideSchedule)) {
            throw new AppException(ErrorCode.FORBIDDEN, "Sinh viên không được phép sử dụng quyền override.");
        }
        if (source == RequestSource.ADMIN && (reason == null || reason.trim().isEmpty())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Thao tác Admin bắt buộc phải có lý do.");
        }

        String requestId = UUID.randomUUID().toString();
        String dedupKey = buildDedupKey(effectiveStudentId, sectionId);
        long effectiveDedupTtl = dedupTtlSeconds > 0 ? dedupTtlSeconds : 10L;

        // Chống double-click / spam bằng Redis SET NX
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                dedupKey,
                requestId,
                effectiveDedupTtl,
                TimeUnit.SECONDS
        );
        if (!Boolean.TRUE.equals(acquired)) {
            throw new AppException(ErrorCode.DUPLICATE_REQUEST,
                    "Yêu cầu đăng ký/hủy lớp học phần này đang được xử lý. Vui lòng thử lại sau vài giây.");
        }

        Instant now = Instant.now();
        String statusKey = buildStatusKey(requestId);
        long effectiveStatusTtl = statusTtlSeconds > 0 ? statusTtlSeconds : 600L;

        EnrollmentStatusResponse pendingStatus = new EnrollmentStatusResponse(
                requestId,
                effectiveStudentId,
                sectionId,
                normalizedSemester,
                STATUS_PENDING,
                null,
                null,
                now
        );

        EnrollmentCommandEvent commandEvent = new EnrollmentCommandEvent(
                requestId,
                effectiveStudentId,
                sectionId,
                normalizedSemester,
                actionType,
                source,
                actorUserId,
                overridePrereq,
                overrideSchedule,
                reason != null ? reason.trim() : null,
                now
        );

        try {
            if (source == RequestSource.ADMIN) {
                String resolvedUsername = (actorUsername != null && !actorUsername.isBlank())
                        ? actorUsername.trim()
                        : "admin-" + actorUserId;
                adminAuditLogRepository.save(AdminAuditLog.builder()
                        .correlationId(requestId)
                        .phase(AuditPhase.REQUESTED)
                        .adminUserId(actorUserId)
                        .adminUsername(resolvedUsername)
                        .action(actionType.name())
                        .targetType("ENROLLMENT")
                        .targetId(String.valueOf(sectionId))
                        .studentId(effectiveStudentId)
                        .reason(reason.trim())
                        .build());
            }

            redisTemplate.opsForValue().set(
                    statusKey,
                    serializeStatus(pendingStatus),
                    effectiveStatusTtl,
                    TimeUnit.SECONDS
            );

            long effectiveKafkaTimeout = kafkaSendTimeoutSeconds > 0 ? kafkaSendTimeoutSeconds : 10L;
            kafkaTemplate.send(KafkaTopics.ENROLLMENT_COMMANDS, String.valueOf(sectionId), commandEvent)
                    .get(effectiveKafkaTimeout, TimeUnit.SECONDS);
        } catch (Exception ex) {
            // Dọn khóa Redis nếu không đẩy được vào Kafka để người dùng thử lại ngay
            redisTemplate.delete(dedupKey);
            redisTemplate.delete(statusKey);
            log.error("Không thể gửi EnrollmentCommandEvent requestId={} lên Kafka: {}", requestId, ex.getMessage(), ex);
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Hệ thống đang bận, không thể tiếp nhận yêu cầu lúc này.");
        }

        return new EnrollmentAcceptedResponse(
                requestId,
                effectiveStudentId,
                sectionId,
                normalizedSemester,
                actionType,
                STATUS_PENDING,
                now
        );
    }

    private String resolveStudentId(RequestSource source, String requestedStudentId, String actorStudentId) {
        if (source == RequestSource.ADMIN) {
            if (requestedStudentId == null || requestedStudentId.isBlank()) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Admin bắt buộc phải truyền studentId.");
            }
            return requestedStudentId.trim();
        }
        if (actorStudentId == null || actorStudentId.isBlank()) {
            throw new AppException(ErrorCode.FORBIDDEN, "Tài khoản không có mã sinh viên hợp lệ.");
        }
        return actorStudentId.trim();
    }

    private void assertOwnership(String targetStudentId, String actorRole, String actorStudentId) {
        if (!"ADMIN".equalsIgnoreCase(actorRole)
                && (actorStudentId == null || !actorStudentId.trim().equals(targetStudentId))) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền xem trạng thái yêu cầu này.");
        }
    }

    private String buildDedupKey(String studentId, Long classSectionId) {
        return "enroll:req:" + studentId + ":" + classSectionId;
    }

    private String buildStatusKey(String requestId) {
        return "enroll:status:" + requestId;
    }

    private String serializeStatus(EnrollmentStatusResponse status) {
        try {
            return objectMapper.writeValueAsString(status);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể tuần tự hóa trạng thái enrollment.", e);
        }
    }

    private EnrollmentStatusResponse deserializeStatus(String json) {
        try {
            return objectMapper.readValue(json, EnrollmentStatusResponse.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể giải mã trạng thái enrollment từ Redis.", e);
        }
    }
}
