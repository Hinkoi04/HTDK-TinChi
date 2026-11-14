package com.lvtn.common.event;

/**
 * Trạng thái kết quả xử lý yêu cầu đăng ký/hủy môn học.
 * Ánh xạ với ENUM('SUCCESS','FAILED') trong DB enrollment_requests.
 */
public enum EnrollmentStatus {
    SUCCESS,
    FAILED
}
