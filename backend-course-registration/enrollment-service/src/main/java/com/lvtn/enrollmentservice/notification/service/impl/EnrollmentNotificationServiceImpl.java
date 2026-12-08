package com.lvtn.enrollmentservice.notification.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.EnrollmentResultEvent;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentStatusResponse;
import com.lvtn.enrollmentservice.notification.service.EnrollmentNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

// Cài đặt đẩy thông báo real-time qua STOMP WebSocket và đồng bộ trạng thái cuối vào Redis
@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentNotificationServiceImpl implements EnrollmentNotificationService {

    private final SimpMessagingTemplate messagingTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Value("${enrollment.intake.status-ttl-seconds:600}")
    private long statusTtlSeconds;

    @Override
    public void notifyResult(EnrollmentResultEvent event) {
        updateRedisStatusSafely(event);

        messagingTemplate.convertAndSend("/topic/enrollments/" + event.studentId(), event);
        messagingTemplate.convertAndSend("/topic/enrollments/request/" + event.requestId(), event);
    }

    private void updateRedisStatusSafely(EnrollmentResultEvent event) {
        try {
            long effectiveTtl = statusTtlSeconds > 0 ? statusTtlSeconds : 600L;
            EnrollmentStatusResponse statusResponse = new EnrollmentStatusResponse(
                    event.requestId(),
                    event.studentId(),
                    event.classSectionId(),
                    event.semesterCode(),
                    event.status().name(),
                    event.failureCode(),
                    event.failureReason(),
                    event.timestamp()
            );
            redisTemplate.opsForValue().set(
                    "enroll:status:" + event.requestId(),
                    objectMapper.writeValueAsString(statusResponse),
                    effectiveTtl,
                    TimeUnit.SECONDS
            );
        } catch (Exception ex) {
            log.warn("Không thể cập nhật trạng thái Redis cho requestId={}: {}", event.requestId(), ex.getMessage());
        }
    }
}
