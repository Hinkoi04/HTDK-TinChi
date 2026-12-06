package com.lvtn.enrollmentservice.enrollment.service;

import com.lvtn.common.event.EnrollmentCommandEvent;

// Lõi xử lý tranh chấp ghế và quy trình đăng ký/hủy môn (1 message = 1 transaction)
public interface SeatAllocationService {

    void processCommand(EnrollmentCommandEvent event, Integer partition, Long offset, int attemptCount);
}
