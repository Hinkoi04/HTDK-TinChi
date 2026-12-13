package com.lvtn.enrollmentservice.enrollment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.EnrollmentActionType;
import com.lvtn.common.event.EnrollmentCommandEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.enrollmentservice.audit.entity.AdminAuditLog;
import com.lvtn.enrollmentservice.audit.entity.AuditPhase;
import com.lvtn.enrollmentservice.audit.repository.AdminAuditLogRepository;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentAcceptedResponse;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentRequestDto;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentStatusResponse;
import com.lvtn.enrollmentservice.enrollment.entity.EnrollmentRequest;
import com.lvtn.enrollmentservice.enrollment.entity.EnrollmentRequestStatus;
import com.lvtn.enrollmentservice.enrollment.repository.EnrollmentRequestRepository;
import com.lvtn.enrollmentservice.enrollment.service.impl.EnrollmentIntakeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentIntakeServiceTest {

    @Mock
    private RedisTokenValidationService tokenValidationService;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private KafkaTemplate<Object, Object> kafkaTemplate;
    @Mock
    private EnrollmentRequestRepository enrollmentRequestRepository;
    @Mock
    private AdminAuditLogRepository adminAuditLogRepository;

    @InjectMocks
    private EnrollmentIntakeServiceImpl intakeService;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(intakeService, "dedupTtlSeconds", 10L);
        ReflectionTestUtils.setField(intakeService, "statusTtlSeconds", 600L);
        ReflectionTestUtils.setField(intakeService, "kafkaSendTimeoutSeconds", 5L);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void submitEnroll_validStudent_setsRedisPendingAndSendsToKafkaWithoutDbWrite() {
        EnrollmentRequestDto dto = new EnrollmentRequestDto(10L, "2026_HK1", null, false, false, null);
        when(valueOperations.setIfAbsent(eq("enroll:req:SV001:10"), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true);
        CompletableFuture<SendResult<Object, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(eq(KafkaTopics.ENROLLMENT_COMMANDS), eq("10"), any(EnrollmentCommandEvent.class)))
                .thenReturn(future);

        EnrollmentAcceptedResponse res = intakeService.submitEnroll(dto, 2L, "student1", "STUDENT", "SV001", 0);

        assertThat(res.status()).isEqualTo("PENDING");
        assertThat(res.studentId()).isEqualTo("SV001");
        assertThat(res.classSectionId()).isEqualTo(10L);
        assertThat(res.actionType()).isEqualTo(EnrollmentActionType.ENROLL);
        assertThat(res.requestId()).isNotBlank();

        verify(valueOperations).set(eq("enroll:status:" + res.requestId()), anyString(), eq(600L), eq(TimeUnit.SECONDS));

        ArgumentCaptor<EnrollmentCommandEvent> eventCaptor = ArgumentCaptor.forClass(EnrollmentCommandEvent.class);
        verify(kafkaTemplate).send(eq(KafkaTopics.ENROLLMENT_COMMANDS), eq("10"), eventCaptor.capture());
        assertThat(eventCaptor.getValue().requestId()).isEqualTo(res.requestId());
        assertThat(eventCaptor.getValue().actionType()).isEqualTo(EnrollmentActionType.ENROLL);
        verifyNoInteractions(enrollmentRequestRepository, adminAuditLogRepository);
    }

    @Test
    void submitEnroll_doubleClick_throwsDuplicateRequest() {
        EnrollmentRequestDto dto = new EnrollmentRequestDto(10L, "2026_HK1", null, false, false, null);
        when(valueOperations.setIfAbsent(eq("enroll:req:SV001:10"), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(false);

        assertThatThrownBy(() -> intakeService.submitEnroll(dto, 2L, "student1", "STUDENT", "SV001", 0))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_REQUEST);

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void submitCancel_validStudent_sendsCancelCommand() {
        when(valueOperations.setIfAbsent(eq("enroll:req:SV001:10"), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true);
        CompletableFuture<SendResult<Object, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(eq(KafkaTopics.ENROLLMENT_COMMANDS), eq("10"), any(EnrollmentCommandEvent.class)))
                .thenReturn(future);

        EnrollmentAcceptedResponse res = intakeService.submitCancel(
                10L, "2026_HK1", null, "Doi lich", 2L, "student1", "STUDENT", "SV001", 0
        );

        assertThat(res.actionType()).isEqualTo(EnrollmentActionType.CANCEL);
        assertThat(res.status()).isEqualTo("PENDING");
    }

    @Test
    void submitEnroll_kafkaFailure_cleansUpRedisKeys() {
        EnrollmentRequestDto dto = new EnrollmentRequestDto(10L, "2026_HK1", null, false, false, null);
        when(valueOperations.setIfAbsent(eq("enroll:req:SV001:10"), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true);
        CompletableFuture<SendResult<Object, Object>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Kafka down"));
        when(kafkaTemplate.send(eq(KafkaTopics.ENROLLMENT_COMMANDS), eq("10"), any(EnrollmentCommandEvent.class)))
                .thenReturn(failedFuture);

        assertThatThrownBy(() -> intakeService.submitEnroll(dto, 2L, "student1", "STUDENT", "SV001", 0))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INTERNAL_ERROR);

        verify(redisTemplate).delete("enroll:req:SV001:10");
        verify(redisTemplate).delete(startsWith("enroll:status:"));
    }

    @Test
    void submitEnroll_admin_recordsRequestedAuditPhaseAndSendsToKafka() {
        EnrollmentRequestDto dto = new EnrollmentRequestDto(10L, "2026_HK1", "SV001", true, false, "Ho tro sinh vien");
        when(valueOperations.setIfAbsent(eq("enroll:req:SV001:10"), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true);
        CompletableFuture<SendResult<Object, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(eq(KafkaTopics.ENROLLMENT_COMMANDS), eq("10"), any(EnrollmentCommandEvent.class)))
                .thenReturn(future);

        EnrollmentAcceptedResponse res = intakeService.submitEnroll(dto, 1L, "admin1", "ADMIN", null, 0);

        ArgumentCaptor<AdminAuditLog> auditCaptor = ArgumentCaptor.forClass(AdminAuditLog.class);
        verify(adminAuditLogRepository).save(auditCaptor.capture());
        AdminAuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getCorrelationId()).isEqualTo(res.requestId());
        assertThat(savedLog.getPhase()).isEqualTo(AuditPhase.REQUESTED);
        assertThat(savedLog.getAdminUserId()).isEqualTo(1L);
        assertThat(savedLog.getAdminUsername()).isEqualTo("admin1");
        assertThat(savedLog.getStudentId()).isEqualTo("SV001");
        assertThat(savedLog.getReason()).isEqualTo("Ho tro sinh vien");
    }

    @Test
    void getStatus_foundInRedis_returnsWithoutDbQuery() throws Exception {
        EnrollmentStatusResponse cached = new EnrollmentStatusResponse(
                "req-1", "SV001", 10L, "2026_HK1", "PENDING", null, null, Instant.now()
        );
        when(valueOperations.get("enroll:status:req-1")).thenReturn(objectMapper.writeValueAsString(cached));

        EnrollmentStatusResponse result = intakeService.getStatus("req-1", 2L, "STUDENT", "SV001", 0);

        assertThat(result.status()).isEqualTo("PENDING");
        assertThat(result.studentId()).isEqualTo("SV001");
        verifyNoInteractions(enrollmentRequestRepository, adminAuditLogRepository);
    }

    @Test
    void getStatus_expiredInRedis_fallsBackToDb() {
        when(valueOperations.get("enroll:status:req-2")).thenReturn(null);
        EnrollmentRequest dbRecord = EnrollmentRequest.builder()
                .requestId("req-2")
                .studentId("SV001")
                .classSectionId(10L)
                .semesterCode("2026_HK1")
                .status(EnrollmentRequestStatus.SUCCESS)
                .processedAt(Instant.now())
                .build();
        when(enrollmentRequestRepository.findByRequestId("req-2")).thenReturn(Optional.of(dbRecord));

        EnrollmentStatusResponse result = intakeService.getStatus("req-2", 2L, "STUDENT", "SV001", 0);

        assertThat(result.status()).isEqualTo("SUCCESS");
        assertThat(result.classSectionId()).isEqualTo(10L);
    }

    @Test
    void getStatus_otherStudent_throwsForbidden() throws Exception {
        EnrollmentStatusResponse cached = new EnrollmentStatusResponse(
                "req-1", "SV002", 10L, "2026_HK1", "PENDING", null, null, Instant.now()
        );
        when(valueOperations.get("enroll:status:req-1")).thenReturn(objectMapper.writeValueAsString(cached));

        assertThatThrownBy(() -> intakeService.getStatus("req-1", 2L, "STUDENT", "SV001", 0))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }
}
