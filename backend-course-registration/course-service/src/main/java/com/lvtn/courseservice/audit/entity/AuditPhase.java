package com.lvtn.courseservice.audit.entity;

// Pha ghi nhận nhật ký thao tác của Admin
public enum AuditPhase {
    DIRECT,
    REQUESTED,
    SUCCEEDED,
    FAILED
}
