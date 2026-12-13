package com.lvtn.enrollmentservice.enrollment.dto;

import com.lvtn.common.event.EnrollmentActionType;

import java.time.Instant;

// DTO phản hồi khi Intake API tiếp nhận yêu cầu vào hàng đợi Kafka
public record EnrollmentAcceptedResponse(
        String requestId,
        String studentId,
        Long classSectionId,
        String semesterCode,
        EnrollmentActionType actionType,
        String status,
        Instant acceptedAt
) {}
