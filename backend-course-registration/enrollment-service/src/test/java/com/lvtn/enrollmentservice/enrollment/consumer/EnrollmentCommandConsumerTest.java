package com.lvtn.enrollmentservice.enrollment.consumer;

import com.lvtn.common.event.EnrollmentCommandEvent;
import com.lvtn.enrollmentservice.dlq.service.DlqService;
import com.lvtn.enrollmentservice.enrollment.service.SeatAllocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentCommandConsumerTest {

    @Mock
    private SeatAllocationService seatAllocationService;
    @Mock
    private DlqService dlqService;
    @Mock
    private Acknowledgment acknowledgment;

    @InjectMocks
    private EnrollmentCommandConsumer consumer;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(consumer, "maxRetries", 3);
        ReflectionTestUtils.setField(consumer, "retryBackoffMs", 100L);
    }

    @Test
    void onEnrollmentCommand_success_acknowledges() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forStudentEnroll("req-ok", "SV001", 10L, "2026_HK1", 2L);

        consumer.onEnrollmentCommand(event, 0, 1L, acknowledgment);

        verify(seatAllocationService).processCommand(event, 0, 1L, 1);
        verify(acknowledgment).acknowledge();
        verifyNoInteractions(dlqService);
    }

    @Test
    void onEnrollmentCommand_retriesThenRoutesToDlqAndCommitsOffset() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forStudentEnroll("req-fail", "SV001", 10L, "2026_HK1", 2L);
        RuntimeException dbError = new RuntimeException("Transient TiDB timeout");
        doThrow(dbError).when(seatAllocationService).processCommand(eq(event), eq(0), eq(2L), anyInt());

        // Lần 1 & 2: nack để retry, chưa ack, chưa ghi DLQ
        consumer.onEnrollmentCommand(event, 0, 2L, acknowledgment);
        consumer.onEnrollmentCommand(event, 0, 2L, acknowledgment);
        verify(acknowledgment, times(2)).nack(Duration.ofMillis(100L));
        verify(acknowledgment, never()).acknowledge();
        verifyNoInteractions(dlqService);

        // Lần 3 (>= maxRetries): ghi vào failed_messages (DLQ) và acknowledge để tránh nghẽn partition
        consumer.onEnrollmentCommand(event, 0, 2L, acknowledgment);
        verify(dlqService).recordFailedCommand(event, 0, 2L, 3, dbError);
        verify(acknowledgment).acknowledge();
    }
}
