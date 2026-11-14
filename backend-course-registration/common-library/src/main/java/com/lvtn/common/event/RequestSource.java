package com.lvtn.common.event;

/**
 * Nguồn phát sinh yêu cầu đăng ký môn học.
 * Ánh xạ với ENUM('STUDENT','ADMIN') trong DB enrollment_requests.
 */
public enum RequestSource {
    STUDENT,
    ADMIN
}
