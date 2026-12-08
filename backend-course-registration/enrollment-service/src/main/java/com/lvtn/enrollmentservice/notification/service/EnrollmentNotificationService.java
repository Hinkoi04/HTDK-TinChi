package com.lvtn.enrollmentservice.notification.service;

import com.lvtn.common.event.EnrollmentResultEvent;

// Nghiệp vụ đẩy thông báo kết quả đăng ký qua WebSocket và cập nhật trạng thái Redis
public interface EnrollmentNotificationService {

    void notifyResult(EnrollmentResultEvent event);
}
