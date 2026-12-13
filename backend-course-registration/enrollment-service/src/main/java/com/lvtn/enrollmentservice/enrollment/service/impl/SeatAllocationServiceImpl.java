package com.lvtn.enrollmentservice.enrollment.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.*;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.enrollmentservice.audit.entity.AdminAuditLog;
import com.lvtn.enrollmentservice.audit.entity.AuditPhase;
import com.lvtn.enrollmentservice.audit.repository.AdminAuditLogRepository;
import com.lvtn.enrollmentservice.catalog.entity.ClassScheduleSnapshot;
import com.lvtn.enrollmentservice.catalog.entity.ClassSeat;
import com.lvtn.enrollmentservice.catalog.entity.SubjectPrerequisiteSnapshot;
import com.lvtn.enrollmentservice.catalog.repository.ClassScheduleSnapshotRepository;
import com.lvtn.enrollmentservice.catalog.repository.ClassSeatRepository;
import com.lvtn.enrollmentservice.catalog.repository.StudentCompletedSubjectRepository;
import com.lvtn.enrollmentservice.catalog.repository.SubjectPrerequisiteSnapshotRepository;
import com.lvtn.enrollmentservice.enrollment.entity.*;
import com.lvtn.enrollmentservice.enrollment.repository.EnrollmentRequestRepository;
import com.lvtn.enrollmentservice.enrollment.repository.StudentEnrollmentRepository;
import com.lvtn.enrollmentservice.enrollment.repository.StudentSemesterLockRepository;
import com.lvtn.enrollmentservice.enrollment.service.SeatAllocationService;
import com.lvtn.enrollmentservice.outbox.entity.OutboxEvent;
import com.lvtn.enrollmentservice.outbox.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

// Cài đặt lõi xử lý tranh chấp ghế theo thứ tự khóa cố định chống Deadlock
@Slf4j
@Service
@RequiredArgsConstructor
public class SeatAllocationServiceImpl implements SeatAllocationService {

    private static final String AGGREGATE_TYPE_ENROLLMENT = "ENROLLMENT";
    private static final String EVENT_TYPE_ENROLLMENT_RESULT = "EnrollmentResultEvent";

    private final EnrollmentRequestRepository enrollmentRequestRepository;
    private final StudentSemesterLockRepository studentSemesterLockRepository;
    private final ClassSeatRepository classSeatRepository;
    private final ClassScheduleSnapshotRepository scheduleSnapshotRepository;
    private final SubjectPrerequisiteSnapshotRepository prerequisiteSnapshotRepository;
    private final StudentCompletedSubjectRepository completedSubjectRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final AdminAuditLogRepository adminAuditLogRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Override
    @Transactional
    public void processCommand(EnrollmentCommandEvent event, Integer partition, Long offset, int attemptCount) {
        // 1. Kiểm tra idempotency
        if (enrollmentRequestRepository.existsByRequestId(event.requestId())) {
            log.debug("Bỏ qua command trùng lặp requestId={}", event.requestId());
            return;
        }

        // 2. Khóa theo sinh viên & học kỳ (FOR UPDATE) trước khi đụng tới class_seats
        Optional<StudentSemesterLock> lockOpt = studentSemesterLockRepository.findByIdForUpdate(
                new StudentSemesterLockId(event.studentId(), event.semesterCode())
        );
        if (lockOpt.isEmpty()) {
            recordOutcome(event, partition, offset, attemptCount, ErrorCode.INVALID_STATE,
                    "Chưa khởi tạo khóa học kỳ cho sinh viên.");
            return;
        }

        // 3. Lấy thông tin lớp học phần replica
        Optional<ClassSeat> classSeatOpt = classSeatRepository.findById(event.classSectionId());
        if (classSeatOpt.isEmpty()) {
            recordOutcome(event, partition, offset, attemptCount, ErrorCode.CLASS_SECTION_NOT_FOUND, null);
            return;
        }
        ClassSeat classSeat = classSeatOpt.get();

        // 4. Thực hiện nghiệp vụ ENROLL hoặc CANCEL
        ErrorCode failure = (event.actionType() == EnrollmentActionType.ENROLL)
                ? handleEnroll(event, classSeat)
                : handleCancel(event);

        // 5. Ghi kết quả vào enrollment_requests + outbox_events + admin_audit_logs (nếu ADMIN)
        recordOutcome(event, partition, offset, attemptCount, failure, null);
    }

    private ErrorCode handleEnroll(EnrollmentCommandEvent event, ClassSeat classSeat) {
        String studentId = event.studentId();
        Long sectionId = event.classSectionId();
        String semesterCode = event.semesterCode();

        if (studentEnrollmentRepository.findByStudentIdAndClassSectionIdAndStatus(
                studentId, sectionId, StudentEnrollmentStatus.ACTIVE).isPresent()) {
            return ErrorCode.ALREADY_ENROLLED;
        }

        if (studentEnrollmentRepository.existsByStudentIdAndSemesterCodeAndSubjectCodeAndStatus(
                studentId, semesterCode, classSeat.getSubjectCode(), StudentEnrollmentStatus.ACTIVE)) {
            return ErrorCode.DUPLICATE_SUBJECT;
        }

        boolean isAdmin = event.requestSource() == RequestSource.ADMIN;

        // Kiểm tra tiên quyết (tôn trọng override_prereq nếu ADMIN)
        if (!(isAdmin && Boolean.TRUE.equals(event.overridePrereq()))) {
            if (isMissingPrerequisites(studentId, classSeat.getSubjectCode())) {
                return ErrorCode.PREREQ_MISSING;
            }
        }

        // Kiểm tra trùng lịch học (tôn trọng override_schedule nếu ADMIN)
        if (!(isAdmin && Boolean.TRUE.equals(event.overrideSchedule()))) {
            if (hasScheduleConflict(studentId, semesterCode, sectionId)) {
                return ErrorCode.SCHEDULE_CONFLICT;
            }
        }

        // Trừ ghế atomic
        int decremented = classSeatRepository.decrementAvailableSeats(sectionId);
        if (decremented == 0) {
            return ErrorCode.CLASS_FULL;
        }

        StudentEnrollment enrollment = StudentEnrollment.builder()
                .studentId(studentId)
                .classSectionId(sectionId)
                .semesterCode(semesterCode)
                .subjectCode(classSeat.getSubjectCode())
                .subjectName(classSeat.getSubjectName())
                .status(StudentEnrollmentStatus.ACTIVE)
                .requestId(event.requestId())
                .build();
        studentEnrollmentRepository.save(enrollment);
        return null;
    }

    private ErrorCode handleCancel(EnrollmentCommandEvent event) {
        Optional<StudentEnrollment> activeOpt = studentEnrollmentRepository.findByStudentIdAndClassSectionIdAndStatus(
                event.studentId(),
                event.classSectionId(),
                StudentEnrollmentStatus.ACTIVE
        );
        if (activeOpt.isEmpty()) {
            return ErrorCode.NOT_ENROLLED;
        }

        StudentEnrollment enrollment = activeOpt.get();
        enrollment.setStatus(StudentEnrollmentStatus.CANCELLED);
        enrollment.setCancelledAt(Instant.now());
        enrollment.setCancelledByUserId(event.requestedByUserId());
        enrollment.setCancelReason(event.reason());
        studentEnrollmentRepository.save(enrollment);

        classSeatRepository.incrementAvailableSeats(event.classSectionId());
        return null;
    }

    private boolean isMissingPrerequisites(String studentId, String subjectCode) {
        List<SubjectPrerequisiteSnapshot> prereqs = prerequisiteSnapshotRepository.findByIdSubjectCode(subjectCode);
        if (prereqs.isEmpty()) {
            return false;
        }
        Set<String> passedSubjects = completedSubjectRepository.findByIdStudentIdAndPassedTrue(studentId).stream()
                .map(s -> s.getId().getSubjectCode())
                .collect(Collectors.toSet());

        return prereqs.stream()
                .anyMatch(p -> !passedSubjects.contains(p.getId().getPrerequisiteCode()));
    }

    private boolean hasScheduleConflict(String studentId, String semesterCode, Long targetSectionId) {
        List<ClassScheduleSnapshot> targetSchedules = scheduleSnapshotRepository.findByIdClassSectionId(targetSectionId);
        if (targetSchedules.isEmpty()) {
            return false;
        }

        List<StudentEnrollment> activeEnrollments = studentEnrollmentRepository.findByStudentIdAndSemesterCodeAndStatus(
                studentId, semesterCode, StudentEnrollmentStatus.ACTIVE
        );
        if (activeEnrollments.isEmpty()) {
            return false;
        }

        List<Long> activeSectionIds = activeEnrollments.stream()
                .map(StudentEnrollment::getClassSectionId)
                .toList();
        List<ClassScheduleSnapshot> existingSchedules = scheduleSnapshotRepository.findByIdClassSectionIdIn(activeSectionIds);

        for (ClassScheduleSnapshot target : targetSchedules) {
            for (ClassScheduleSnapshot existing : existingSchedules) {
                if (Objects.equals(target.getId().getDayOfWeek(), existing.getId().getDayOfWeek())
                        && target.getId().getStartPeriod() <= existing.getEndPeriod()
                        && existing.getId().getStartPeriod() <= target.getEndPeriod()) {
                    return true;
                }
            }
        }
        return false;
    }

    private void recordOutcome(
            EnrollmentCommandEvent event,
            Integer partition,
            Long offset,
            int attemptCount,
            ErrorCode failureCode,
            String customReason
    ) {
        boolean isSuccess = failureCode == null;
        Instant now = Instant.now();
        String failureReason = isSuccess ? null
                : (customReason != null && !customReason.isBlank() ? customReason : failureCode.getMessage());

        EnrollmentRequest requestRecord = EnrollmentRequest.builder()
                .requestId(event.requestId())
                .studentId(event.studentId())
                .classSectionId(event.classSectionId())
                .semesterCode(event.semesterCode())
                .status(isSuccess ? EnrollmentRequestStatus.SUCCESS : EnrollmentRequestStatus.FAILED)
                .failureCode(isSuccess ? null : failureCode.getCode())
                .failureReason(failureReason)
                .requestSource(event.requestSource())
                .requestedByUserId(event.requestedByUserId())
                .overridePrereq(Boolean.TRUE.equals(event.overridePrereq()))
                .overrideSchedule(Boolean.TRUE.equals(event.overrideSchedule()))
                .kafkaPartition(partition)
                .kafkaOffset(offset)
                .attemptCount(attemptCount)
                .processedAt(now)
                .build();
        enrollmentRequestRepository.save(requestRecord);

        String eventId = UUID.randomUUID().toString();
        EnrollmentResultEvent resultEvent = isSuccess
                ? EnrollmentResultEvent.success(
                        eventId, event.requestId(), event.studentId(),
                        event.classSectionId(), event.actionType(), event.semesterCode())
                : EnrollmentResultEvent.failure(
                        eventId, event.requestId(), event.studentId(),
                        event.classSectionId(), event.actionType(), event.semesterCode(),
                        failureCode, failureReason);

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .eventId(eventId)
                .shardId(OutboxShardUtils.calculateShardId(event.requestId()))
                .aggregateType(AGGREGATE_TYPE_ENROLLMENT)
                .aggregateId(event.requestId())
                .eventType(EVENT_TYPE_ENROLLMENT_RESULT)
                .payload(serializeResult(resultEvent))
                .build();
        outboxEventRepository.save(outboxEvent);

        if (event.requestSource() == RequestSource.ADMIN) {
            AdminAuditLog auditLog = AdminAuditLog.builder()
                    .correlationId(event.requestId())
                    .phase(isSuccess ? AuditPhase.SUCCEEDED : AuditPhase.FAILED)
                    .adminUserId(event.requestedByUserId())
                    .adminUsername("admin-" + event.requestedByUserId())
                    .action(event.actionType().name())
                    .targetType(AGGREGATE_TYPE_ENROLLMENT)
                    .targetId(String.valueOf(event.classSectionId()))
                    .studentId(event.studentId())
                    .reason(event.reason())
                    .outcomeDetail(failureReason)
                    .build();
            adminAuditLogRepository.save(auditLog);
        }
    }

    private String serializeResult(EnrollmentResultEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể tuần tự hóa EnrollmentResultEvent sang JSON.", e);
        }
    }
}
