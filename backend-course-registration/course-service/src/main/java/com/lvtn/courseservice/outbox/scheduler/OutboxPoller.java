package com.lvtn.courseservice.outbox.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.ClassSectionUpsertedEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.courseservice.outbox.entity.OutboxEvent;
import com.lvtn.courseservice.outbox.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

// Job định kỳ quét outbox_events chưa publish và đẩy lên Kafka topic course.section.events
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPoller {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Value("${course.outbox.batch-size:50}")
    private int batchSize;

    @Value("${course.outbox.send-timeout-seconds:10}")
    private long sendTimeoutSeconds;

    @Scheduled(fixedDelayString = "${course.outbox.poll-delay-ms:1000}")
    public void pollAndPublish() {
        int publishedCount = pollAndPublishBatch();
        if (publishedCount > 0) {
            log.debug("OutboxPoller đã publish {} sự kiện lên topic {}", publishedCount, KafkaTopics.COURSE_SECTION_EVENTS);
        }
    }

    // Quét và publish từng batch theo thứ tự id ASC, dừng ngay khi gặp lỗi để đảm bảo thứ tự
    public int pollAndPublishBatch() {
        int effectiveBatchSize = batchSize > 0 ? batchSize : 50;
        long effectiveTimeout = sendTimeoutSeconds > 0 ? sendTimeoutSeconds : 10L;

        List<OutboxEvent> pendingEvents = outboxEventRepository.findByPublishedAtIsNullOrderByIdAsc(
                PageRequest.of(0, effectiveBatchSize)
        );
        if (pendingEvents.isEmpty()) {
            return 0;
        }

        int publishedCount = 0;
        for (OutboxEvent event : pendingEvents) {
            try {
                ClassSectionUpsertedEvent payload = objectMapper.readValue(
                        event.getPayload(),
                        ClassSectionUpsertedEvent.class
                );

                kafkaTemplate.send(KafkaTopics.COURSE_SECTION_EVENTS, event.getAggregateId(), payload)
                        .get(effectiveTimeout, TimeUnit.SECONDS);

                event.setPublishedAt(Instant.now());
                outboxEventRepository.save(event);
                publishedCount++;
            } catch (Exception ex) {
                log.error("Không thể publish outbox_event id={} (aggregateId={}): {}",
                        event.getId(), event.getAggregateId(), ex.getMessage(), ex);
                break;
            }
        }
        return publishedCount;
    }
}
