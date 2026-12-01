package com.lvtn.enrollmentservice.dlq.entity;

// Trạng thái xử lý bản ghi lỗi trong Dead Letter Queue (failed_messages)
public enum FailedMessageStatus {
    OPEN,
    RETRIED,
    RESOLVED
}
