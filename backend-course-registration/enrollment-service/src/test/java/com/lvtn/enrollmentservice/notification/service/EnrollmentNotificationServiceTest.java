package com.lvtn.enrollmentservice.notification.service;

import com.lvtn.common.event.EnrollmentActionType;
import com.lvtn.common.event.EnrollmentResultEvent;
import com.lvtn.enrollmentservice.notification.service.impl.EnrollmentNotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentNotificationServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private EnrollmentNotificationServiceImpl notificationService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(notificationService, "statusTtlSeconds", 600L);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void notifyResult_sendsWebSocketTopicsAndUpdatesRedisStatus() {
        EnrollmentResultEvent event = EnrollmentResultEvent.success(
                "evt-1", "req-1", "SV001", 10L, EnrollmentActionType.ENROLL, "2026_HK1"
        );

        notificationService.notifyResult(event);

        verify(valueOperations).set(eq("enroll:status:req-1"), contains("\"status\":\"SUCCESS\""), eq(600L), eq(TimeUnit.SECONDS));
        verify(messagingTemplate).convertAndSend("/topic/enrollments/SV001", event);
        verify(messagingTemplate).convertAndSend("/topic/enrollments/request/req-1", event);
    }
}
