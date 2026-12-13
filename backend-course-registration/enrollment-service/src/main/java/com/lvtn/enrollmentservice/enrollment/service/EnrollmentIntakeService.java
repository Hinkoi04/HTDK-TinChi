package com.lvtn.enrollmentservice.enrollment.service;

import com.lvtn.common.event.RequestSource;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentAcceptedResponse;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentRequestDto;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentStatusResponse;

// Nghiệp vụ Intake API tiếp nhận yêu cầu đăng ký/hủy môn vào Kafka
public interface EnrollmentIntakeService {

    EnrollmentAcceptedResponse submitEnroll(
            EnrollmentRequestDto request,
            Long actorUserId,
            String actorUsername,
            String actorRole,
            String actorStudentId,
            Integer tokenVersion
    );

    EnrollmentAcceptedResponse submitCancel(
            Long sectionId,
            String semesterCode,
            String targetStudentId,
            String reason,
            Long actorUserId,
            String actorUsername,
            String actorRole,
            String actorStudentId,
            Integer tokenVersion
    );

    EnrollmentStatusResponse getStatus(
            String requestId,
            Long actorUserId,
            String actorRole,
            String actorStudentId,
            Integer tokenVersion
    );

    default RequestSource resolveSource(String role) {
        return "ADMIN".equalsIgnoreCase(role) ? RequestSource.ADMIN : RequestSource.STUDENT;
    }
}
