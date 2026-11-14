package com.lvtn.common.event;

import com.lvtn.common.exception.ErrorCode;

import java.time.Instant;
import java.util.Objects;

/**
 * Event kết quả xử lý đăng ký/hủy môn từ enrollment-service outbox gửi sang Notification/WebSocket.
 * Được lưu trong outbox_events của enrollment_db (chia theo shard_id từ 0..15).
 *
 * @param eventId        ID duy nhất của outbox event (UUID)
 * @param requestId      Mã định danh request gốc (UUID)
 * @param studentId      Mã sinh viên
 * @param classSectionId ID lớp học phần
 * @param status         Kết quả: SUCCESS hoặc FAILED
 * @param failureCode    Mã lỗi (nếu FAILED, null nếu SUCCESS)
 * @param failureReason  Chi tiết lý do lỗi (nếu FAILED, null nếu SUCCESS)
 * @param actionType     Hành động đã xử lý: ENROLL hoặc CANCEL
 * @param semesterCode   Mã học kỳ
 * @param timestamp      Thời điểm hoàn tất xử lý
 */
public record EnrollmentResultEvent(
        String eventId,
        String requestId,
        String studentId,
        Long classSectionId,
        EnrollmentStatus status,
        String failureCode,
        String failureReason,
        EnrollmentActionType actionType,
        String semesterCode,
        Instant timestamp
) {
    public EnrollmentResultEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(requestId, "requestId must not be null");
        Objects.requireNonNull(studentId, "studentId must not be null");
        Objects.requireNonNull(classSectionId, "classSectionId must not be null");
        Objects.requireNonNull(status, "status must not be null");

        if (eventId.isBlank()) {
            throw new IllegalArgumentException("eventId must not be blank");
        }
        if (requestId.isBlank()) {
            throw new IllegalArgumentException("requestId must not be blank");
        }
        if (studentId.isBlank()) {
            throw new IllegalArgumentException("studentId must not be blank");
        }

        if (status == EnrollmentStatus.FAILED && (failureCode == null || failureCode.isBlank())) {
            throw new IllegalArgumentException("failureCode must not be blank when status is FAILED");
        }
        if (status == EnrollmentStatus.SUCCESS) {
            failureCode = null;
            failureReason = null;
        }

        timestamp = timestamp != null ? timestamp : Instant.now();
    }

    public EnrollmentResultEvent(
            String eventId,
            String requestId,
            String studentId,
            Long classSectionId,
            EnrollmentStatus status,
            String failureCode,
            String failureReason
    ) {
        this(eventId, requestId, studentId, classSectionId, status, failureCode, failureReason, null, null, Instant.now());
    }

    public static EnrollmentResultEvent success(
            String eventId,
            String requestId,
            String studentId,
            Long classSectionId,
            EnrollmentActionType actionType,
            String semesterCode
    ) {
        return new EnrollmentResultEvent(
                eventId, requestId, studentId, classSectionId,
                EnrollmentStatus.SUCCESS, null, null,
                actionType, semesterCode, Instant.now()
        );
    }

    public static EnrollmentResultEvent failure(
            String eventId,
            String requestId,
            String studentId,
            Long classSectionId,
            EnrollmentActionType actionType,
            String semesterCode,
            String failureCode,
            String failureReason
    ) {
        return new EnrollmentResultEvent(
                eventId, requestId, studentId, classSectionId,
                EnrollmentStatus.FAILED, failureCode, failureReason,
                actionType, semesterCode, Instant.now()
        );
    }

    public static EnrollmentResultEvent failure(
            String eventId,
            String requestId,
            String studentId,
            Long classSectionId,
            EnrollmentActionType actionType,
            String semesterCode,
            ErrorCode errorCode
    ) {
        Objects.requireNonNull(errorCode, "errorCode must not be null");
        return failure(eventId, requestId, studentId, classSectionId, actionType, semesterCode, errorCode.getCode(), errorCode.getMessage());
    }

    public static EnrollmentResultEvent failure(
            String eventId,
            String requestId,
            String studentId,
            Long classSectionId,
            EnrollmentActionType actionType,
            String semesterCode,
            ErrorCode errorCode,
            String customReason
    ) {
        Objects.requireNonNull(errorCode, "errorCode must not be null");
        String reason = (customReason != null && !customReason.isBlank()) ? customReason : errorCode.getMessage();
        return failure(eventId, requestId, studentId, classSectionId, actionType, semesterCode, errorCode.getCode(), reason);
    }
}
