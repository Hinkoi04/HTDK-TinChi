package com.lvtn.enrollmentservice.enrollment.consumer;

import com.lvtn.common.event.EnrollmentCommandEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.enrollmentservice.dlq.service.DlqService;
import com.lvtn.enrollmentservice.enrollment.service.SeatAllocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

// Consumer xử lý tuần tự các yêu cầu đăng ký/hủy môn từ topic enrollment.commands
@Slf4j
@Component
@RequiredArgsConstructor
public class EnrollmentCommandConsumer {

    private final SeatAllocationService seatAllocationService;
    private final DlqService dlqService;
    private final ConcurrentMap<String, Integer> retryCounts = new ConcurrentHashMap<>();

    @Value("${enrollment.consumer.max-retries:3}")
    private int maxRetries;

    @Value("${enrollment.consumer.retry-backoff-ms:500}")
    private long retryBackoffMs;

    @KafkaListener(
            topics = KafkaTopics.ENROLLMENT_COMMANDS,
            groupId = "${spring.kafka.consumer.group-id:enrollment-group}"
    )
    public void onEnrollmentCommand(
            EnrollmentCommandEvent event,
            @Header(name = KafkaHeaders.RECEIVED_PARTITION, required = false) Integer partition,
            @Header(name = KafkaHeaders.OFFSET, required = false) Long offset,
            Acknowledgment acknowledgment
    ) {
        if (event == null) {
            acknowledgment.acknowledge();
            return;
        }

        int effectiveMaxRetries = maxRetries > 0 ? maxRetries : 3;
        long effectiveBackoff = retryBackoffMs > 0 ? retryBackoffMs : 500L;
        String retryKey = event.requestId();
        int attempt = retryCounts.getOrDefault(retryKey, 0) + 1;

        try {
            seatAllocationService.processCommand(event, partition, offset, attempt);
            retryCounts.remove(retryKey);
            acknowledgment.acknowledge();
        } catch (Exception ex) {
            log.error("Lỗi hệ thống khi xử lý requestId={} (lần thử {}/{}): {}",
                    event.requestId(), attempt, effectiveMaxRetries, ex.getMessage(), ex);

            if (attempt >= effectiveMaxRetries) {
                dlqService.recordFailedCommand(event, partition, offset, attempt, ex);
                retryCounts.remove(retryKey);
                acknowledgment.acknowledge();
            } else {
                retryCounts.put(retryKey, attempt);
                acknowledgment.nack(Duration.ofMillis(effectiveBackoff));
            }
        }
    }
}
