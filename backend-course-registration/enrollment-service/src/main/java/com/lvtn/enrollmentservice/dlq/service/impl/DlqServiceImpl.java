package com.lvtn.enrollmentservice.dlq.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.EnrollmentCommandEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessage;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessageStatus;
import com.lvtn.enrollmentservice.dlq.repository.FailedMessageRepository;
import com.lvtn.enrollmentservice.dlq.service.DlqService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Cài đặt lưu message lỗi vào bảng failed_messages (DLQ) trong transaction độc lập
@Slf4j
@Service
@RequiredArgsConstructor
public class DlqServiceImpl implements DlqService {

    private final FailedMessageRepository failedMessageRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedCommand(
            EnrollmentCommandEvent event,
            Integer partition,
            Long offset,
            int attemptCount,
            Throwable cause
    ) {
        if (failedMessageRepository.existsByRequestId(event.requestId())) {
            return;
        }

        String errorMsg = cause != null && cause.getMessage() != null
                ? cause.getMessage()
                : (cause != null ? cause.getClass().getSimpleName() : "Unknown system error");
        if (errorMsg.length() > 1000) {
            errorMsg = errorMsg.substring(0, 1000);
        }

        FailedMessage dlq = FailedMessage.builder()
                .requestId(event.requestId())
                .topic(KafkaTopics.ENROLLMENT_COMMANDS)
                .kafkaPartition(partition)
                .kafkaOffset(offset)
                .payload(serializePayload(event))
                .errorMessage(errorMsg)
                .attemptCount(attemptCount)
                .status(FailedMessageStatus.OPEN)
                .build();

        failedMessageRepository.save(dlq);
        log.error("Đã chuyển requestId={} sang DLQ (failed_messages) sau {} lần thử: {}",
                event.requestId(), attemptCount, errorMsg);
    }

    private String serializePayload(EnrollmentCommandEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể tuần tự hóa EnrollmentCommandEvent sang JSON.", e);
        }
    }
}
