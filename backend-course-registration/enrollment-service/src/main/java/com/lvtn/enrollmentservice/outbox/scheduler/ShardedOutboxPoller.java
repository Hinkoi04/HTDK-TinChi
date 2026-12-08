package com.lvtn.enrollmentservice.outbox.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.EnrollmentResultEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.common.event.OutboxShardUtils;
import com.lvtn.enrollmentservice.notification.service.EnrollmentNotificationService;
import com.lvtn.enrollmentservice.outbox.entity.OutboxEvent;
import com.lvtn.enrollmentservice.outbox.repository.OutboxEventRepository;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

// Poller quét song song 16 shard (0..15) của outbox_events, đẩy Kafka và bắn WebSocket notification
@Slf4j
@Component
@RequiredArgsConstructor
public class ShardedOutboxPoller {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final EnrollmentNotificationService notificationService;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    private final ExecutorService shardExecutor = Executors.newFixedThreadPool(OutboxShardUtils.TOTAL_SHARDS);

    @Value("${enrollment.outbox.batch-size:50}")
    private int batchSize;

    @Value("${enrollment.outbox.send-timeout-seconds:10}")
    private long sendTimeoutSeconds;

    @Scheduled(fixedDelayString = "${enrollment.outbox.poll-delay-ms:500}")
    public void pollAllShards() {
        int totalPublished = pollAllShardsOnce();
        if (totalPublished > 0) {
            log.debug("ShardedOutboxPoller đã publish {} sự kiện lên topic {}", totalPublished, KafkaTopics.ENROLLMENT_RESULTS);
        }
    }

    // Quét song song tất cả 16 shard (0..15) và chờ hoàn tất lượt poll
    public int pollAllShardsOnce() {
        List<CompletableFuture<Integer>> futures = new ArrayList<>(OutboxShardUtils.TOTAL_SHARDS);
        for (int shardId = 0; shardId < OutboxShardUtils.TOTAL_SHARDS; shardId++) {
            final int currentShard = shardId;
            futures.add(CompletableFuture.supplyAsync(() -> pollShard(currentShard), shardExecutor));
        }
        return futures.stream()
                .mapToInt(CompletableFuture::join)
                .sum();
    }

    // Quét và publish một shard cụ thể theo thứ tự created_at ASC
    public int pollShard(int shardId) {
        int effectiveBatchSize = batchSize > 0 ? batchSize : 50;
        long effectiveTimeout = sendTimeoutSeconds > 0 ? sendTimeoutSeconds : 10L;

        List<OutboxEvent> pendingEvents = outboxEventRepository.findByShardIdAndPublishedAtIsNullOrderByCreatedAtAsc(
                shardId,
                PageRequest.of(0, effectiveBatchSize)
        );
        if (pendingEvents.isEmpty()) {
            return 0;
        }

        int publishedCount = 0;
        for (OutboxEvent event : pendingEvents) {
            try {
                EnrollmentResultEvent resultEvent = objectMapper.readValue(
                        event.getPayload(),
                        EnrollmentResultEvent.class
                );

                kafkaTemplate.send(KafkaTopics.ENROLLMENT_RESULTS, resultEvent.studentId(), resultEvent)
                        .get(effectiveTimeout, TimeUnit.SECONDS);

                notificationService.notifyResult(resultEvent);

                event.setPublishedAt(Instant.now());
                outboxEventRepository.save(event);
                publishedCount++;
            } catch (Exception ex) {
                log.error("Lỗi publish outbox_event id={} (shard={}): {}",
                        event.getId(), shardId, ex.getMessage(), ex);
                break;
            }
        }
        return publishedCount;
    }

    @PreDestroy
    public void shutdownExecutor() {
        shardExecutor.shutdown();
    }
}
