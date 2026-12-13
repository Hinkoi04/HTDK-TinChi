package com.lvtn.enrollmentservice.enrollment.dto;

import java.time.Instant;

// DTO trạng thái xử lý yêu cầu đăng ký/hủy môn
public record EnrollmentStatusResponse(
        String requestId,
        String studentId,
        Long classSectionId,
        String semesterCode,
        String status,
        String failureCode,
        String failureReason,
        Instant updatedAt
) {}
