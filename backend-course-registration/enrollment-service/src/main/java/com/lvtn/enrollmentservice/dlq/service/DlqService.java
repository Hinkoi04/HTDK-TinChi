package com.lvtn.enrollmentservice.dlq.service;

import com.lvtn.common.event.EnrollmentCommandEvent;

// Nghiệp vụ ghi nhận message lỗi vào Dead Letter Queue (failed_messages)
public interface DlqService {

    void recordFailedCommand(
            EnrollmentCommandEvent event,
            Integer partition,
            Long offset,
            int attemptCount,
            Throwable cause
    );
}
