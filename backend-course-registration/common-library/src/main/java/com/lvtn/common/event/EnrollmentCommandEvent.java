package com.lvtn.common.event;

import java.time.Instant;
import java.util.Objects;

/**
 * Command Event gửi từ Intake API sang Seat Allocation Consumer qua Kafka topic 'enrollment.commands'.
 * Key của Kafka message là classSectionId (chuỗi) để đảm bảo tuần tự hóa theo từng lớp học phần.
 *
 * @param requestId         Mã định danh duy nhất của yêu cầu (UUID)
 * @param studentId         Mã sinh viên
 * @param classSectionId    ID lớp học phần cần đăng ký / hủy
 * @param semesterCode      Mã học kỳ
 * @param actionType        Hành động: ENROLL hoặc CANCEL
 * @param requestSource     Nguồn yêu cầu: STUDENT hoặc ADMIN
 * @param requestedByUserId ID tài khoản người gửi (bắt buộc nếu nguồn là ADMIN)
 * @param overridePrereq    Bỏ qua điều kiện tiên quyết (chỉ ADMIN được phép)
 * @param overrideSchedule  Bỏ qua trùng lịch học (chỉ ADMIN được phép)
 * @param reason            Lý do (bắt buộc nếu nguồn là ADMIN)
 * @param timestamp         Thời điểm tạo yêu cầu
 */
public record EnrollmentCommandEvent(
        String requestId,
        String studentId,
        Long classSectionId,
        String semesterCode,
        EnrollmentActionType actionType,
        RequestSource requestSource,
        Long requestedByUserId,
        Boolean overridePrereq,
        Boolean overrideSchedule,
        String reason,
        Instant timestamp
) {
    public EnrollmentCommandEvent {
        Objects.requireNonNull(requestId, "requestId must not be null");
        Objects.requireNonNull(studentId, "studentId must not be null");
        Objects.requireNonNull(classSectionId, "classSectionId must not be null");
        Objects.requireNonNull(semesterCode, "semesterCode must not be null");
        Objects.requireNonNull(actionType, "actionType must not be null");
        Objects.requireNonNull(requestSource, "requestSource must not be null");

        if (requestId.isBlank()) {
            throw new IllegalArgumentException("requestId must not be blank");
        }
        if (studentId.isBlank()) {
            throw new IllegalArgumentException("studentId must not be blank");
        }
        if (semesterCode.isBlank()) {
            throw new IllegalArgumentException("semesterCode must not be blank");
        }

        overridePrereq = overridePrereq != null ? overridePrereq : false;
        overrideSchedule = overrideSchedule != null ? overrideSchedule : false;
        timestamp = timestamp != null ? timestamp : Instant.now();

        // Ràng buộc schema: chk_override_admin_only
        if (requestSource == RequestSource.STUDENT && (overridePrereq || overrideSchedule)) {
            throw new IllegalArgumentException("Students cannot override prerequisite or schedule constraints");
        }

        // Ràng buộc schema: chk_admin_has_actor
        if (requestSource == RequestSource.ADMIN && requestedByUserId == null) {
            throw new IllegalArgumentException("Admin requests must include requestedByUserId");
        }

        // Ràng buộc schema: chk_reason_not_blank
        if (requestSource == RequestSource.ADMIN && (reason == null || reason.trim().isEmpty())) {
            throw new IllegalArgumentException("Admin requests must include a non-blank reason");
        }
    }

    public EnrollmentCommandEvent(
            String requestId,
            String studentId,
            Long classSectionId,
            String semesterCode,
            EnrollmentActionType actionType,
            RequestSource requestSource,
            Long requestedByUserId,
            Boolean overridePrereq,
            Boolean overrideSchedule,
            String reason
    ) {
        this(requestId, studentId, classSectionId, semesterCode, actionType, requestSource,
                requestedByUserId, overridePrereq, overrideSchedule, reason, Instant.now());
    }

    public static EnrollmentCommandEvent forStudentEnroll(
            String requestId,
            String studentId,
            Long classSectionId,
            String semesterCode,
            Long studentUserId
    ) {
        return new EnrollmentCommandEvent(
                requestId, studentId, classSectionId, semesterCode,
                EnrollmentActionType.ENROLL, RequestSource.STUDENT,
                studentUserId, false, false, null, Instant.now()
        );
    }

    public static EnrollmentCommandEvent forStudentCancel(
            String requestId,
            String studentId,
            Long classSectionId,
            String semesterCode,
            Long studentUserId,
            String reason
    ) {
        return new EnrollmentCommandEvent(
                requestId, studentId, classSectionId, semesterCode,
                EnrollmentActionType.CANCEL, RequestSource.STUDENT,
                studentUserId, false, false, reason, Instant.now()
        );
    }

    public static EnrollmentCommandEvent forAdminEnroll(
            String requestId,
            String studentId,
            Long classSectionId,
            String semesterCode,
            Long adminUserId,
            boolean overridePrereq,
            boolean overrideSchedule,
            String reason
    ) {
        return new EnrollmentCommandEvent(
                requestId, studentId, classSectionId, semesterCode,
                EnrollmentActionType.ENROLL, RequestSource.ADMIN,
                adminUserId, overridePrereq, overrideSchedule, reason, Instant.now()
        );
    }

    public static EnrollmentCommandEvent forAdminCancel(
            String requestId,
            String studentId,
            Long classSectionId,
            String semesterCode,
            Long adminUserId,
            String reason
    ) {
        return new EnrollmentCommandEvent(
                requestId, studentId, classSectionId, semesterCode,
                EnrollmentActionType.CANCEL, RequestSource.ADMIN,
                adminUserId, false, false, reason, Instant.now()
        );
    }
}
