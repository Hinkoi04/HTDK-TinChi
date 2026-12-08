package com.lvtn.enrollmentservice.outbox.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.EnrollmentActionType;
import com.lvtn.common.event.EnrollmentResultEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.common.event.OutboxShardUtils;
import com.lvtn.enrollmentservice.notification.service.EnrollmentNotificationService;
import com.lvtn.enrollmentservice.outbox.entity.OutboxEvent;
import com.lvtn.enrollmentservice.outbox.repository.OutboxEventRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShardedOutboxPollerTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Mock
    private KafkaTemplate<Object, Object> kafkaTemplate;
    @Mock
    private EnrollmentNotificationService notificationService;

    @InjectMocks
    private ShardedOutboxPoller poller;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(poller, "batchSize", 50);
        ReflectionTestUtils.setField(poller, "sendTimeoutSeconds", 5L);
    }

    @AfterEach
    void tearDown() {
        poller.shutdownExecutor();
    }

    @Test
    void pollAllShardsOnce_pollsAll16ShardsAndPublishesKafkaAndWebSocket() throws Exception {
        EnrollmentResultEvent result1 = EnrollmentResultEvent.success(
                "evt-1", "req-1", "SV001", 10L, EnrollmentActionType.ENROLL, "2026_HK1"
        );
        OutboxEvent outbox1 = OutboxEvent.builder()
                .id(1L)
                .eventId("evt-1")
                .shardId(3)
                .aggregateType("ENROLLMENT")
                .aggregateId("req-1")
                .eventType("EnrollmentResultEvent")
                .payload(objectMapper.writeValueAsString(result1))
                .build();

        when(outboxEventRepository.findByShardIdAndPublishedAtIsNullOrderByCreatedAtAsc(anyInt(), any(Pageable.class)))
                .thenReturn(List.of());
        when(outboxEventRepository.findByShardIdAndPublishedAtIsNullOrderByCreatedAtAsc(eq(3), any(Pageable.class)))
                .thenReturn(List.of(outbox1));

        CompletableFuture<SendResult<Object, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(eq(KafkaTopics.ENROLLMENT_RESULTS), eq("SV001"), any(EnrollmentResultEvent.class)))
                .thenReturn(future);

        int published = poller.pollAllShardsOnce();

        assertThat(published).isEqualTo(1);
        assertThat(outbox1.getPublishedAt()).isNotNull();
        for (int shard = 0; shard < OutboxShardUtils.TOTAL_SHARDS; shard++) {
            verify(outboxEventRepository).findByShardIdAndPublishedAtIsNullOrderByCreatedAtAsc(eq(shard), any(Pageable.class));
        }
        verify(kafkaTemplate).send(eq(KafkaTopics.ENROLLMENT_RESULTS), eq("SV001"), any(EnrollmentResultEvent.class));
        verify(notificationService).notifyResult(any(EnrollmentResultEvent.class));
        verify(outboxEventRepository).save(outbox1);
    }

    @Test
    void pollShard_kafkaFailure_doesNotNotifyOrMarkPublished() throws Exception {
        EnrollmentResultEvent result1 = EnrollmentResultEvent.success(
                "evt-2", "req-2", "SV001", 10L, EnrollmentActionType.ENROLL, "2026_HK1"
        );
        OutboxEvent outbox = OutboxEvent.builder()
                .id(2L)
                .eventId("evt-2")
                .shardId(5)
                .aggregateType("ENROLLMENT")
                .aggregateId("req-2")
                .eventType("EnrollmentResultEvent")
                .payload(objectMapper.writeValueAsString(result1))
                .build();

        when(outboxEventRepository.findByShardIdAndPublishedAtIsNullOrderByCreatedAtAsc(eq(5), any(Pageable.class)))
                .thenReturn(List.of(outbox));

        CompletableFuture<SendResult<Object, Object>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Kafka down"));
        when(kafkaTemplate.send(eq(KafkaTopics.ENROLLMENT_RESULTS), eq("SV001"), any(EnrollmentResultEvent.class)))
                .thenReturn(failedFuture);

        int published = poller.pollShard(5);

        assertThat(published).isZero();
        assertThat(outbox.getPublishedAt()).isNull();
        verifyNoInteractions(notificationService);
        verify(outboxEventRepository, never()).save(any());
    }
}
