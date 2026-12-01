package com.lvtn.courseservice.outbox.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.ClassSectionUpsertedEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.common.event.ScheduleSlot;
import com.lvtn.courseservice.outbox.entity.OutboxEvent;
import com.lvtn.courseservice.outbox.repository.OutboxEventRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPollerTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private KafkaTemplate<Object, Object> kafkaTemplate;

    @InjectMocks
    private OutboxPoller outboxPoller;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(outboxPoller, "batchSize", 50);
        ReflectionTestUtils.setField(outboxPoller, "sendTimeoutSeconds", 5L);
    }

    @Test
    void pollAndPublishBatch_emptyOutbox_doesNothing() {
        when(outboxEventRepository.findByPublishedAtIsNullOrderByIdAsc(any(Pageable.class)))
                .thenReturn(List.of());

        int count = outboxPoller.pollAndPublishBatch();

        assertThat(count).isZero();
        verifyNoInteractions(kafkaTemplate);
        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void pollAndPublishBatch_success_publishesToKafkaAndSetsPublishedAt() throws Exception {
        ClassSectionUpsertedEvent eventPayload = new ClassSectionUpsertedEvent(
                10L, "CS101", "Nhap mon lap trinh", "2026_HK1", 60, 1L,
                List.of(new ScheduleSlot(2, 1, 3))
        );
        OutboxEvent outboxEvent = OutboxEvent.builder()
                .id(1L)
                .aggregateType("CLASS_SECTION")
                .aggregateId("10")
                .eventType("ClassSectionUpsertedEvent")
                .payload(objectMapper.writeValueAsString(eventPayload))
                .build();

        when(outboxEventRepository.findByPublishedAtIsNullOrderByIdAsc(any(Pageable.class)))
                .thenReturn(List.of(outboxEvent));
        CompletableFuture<SendResult<Object, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(eq(KafkaTopics.COURSE_SECTION_EVENTS), eq("10"), any(ClassSectionUpsertedEvent.class)))
                .thenReturn(future);

        int count = outboxPoller.pollAndPublishBatch();

        assertThat(count).isEqualTo(1);
        assertThat(outboxEvent.getPublishedAt()).isNotNull();
        verify(kafkaTemplate).send(eq(KafkaTopics.COURSE_SECTION_EVENTS), eq("10"), any(ClassSectionUpsertedEvent.class));
        verify(outboxEventRepository).save(outboxEvent);
    }

    @Test
    void pollAndPublishBatch_kafkaFailure_stopsBatchAndDoesNotMarkFailedEventPublished() throws Exception {
        ClassSectionUpsertedEvent payload1 = new ClassSectionUpsertedEvent(
                10L, "CS101", "Nhap mon lap trinh", "2026_HK1", 60, 1L, List.of()
        );
        ClassSectionUpsertedEvent payload2 = new ClassSectionUpsertedEvent(
                10L, "CS101", "Nhap mon lap trinh", "2026_HK1", 80, 2L, List.of()
        );

        OutboxEvent event1 = OutboxEvent.builder()
                .id(1L).aggregateType("CLASS_SECTION").aggregateId("10")
                .eventType("ClassSectionUpsertedEvent")
                .payload(objectMapper.writeValueAsString(payload1))
                .build();
        OutboxEvent event2 = OutboxEvent.builder()
                .id(2L).aggregateType("CLASS_SECTION").aggregateId("10")
                .eventType("ClassSectionUpsertedEvent")
                .payload(objectMapper.writeValueAsString(payload2))
                .build();

        when(outboxEventRepository.findByPublishedAtIsNullOrderByIdAsc(any(Pageable.class)))
                .thenReturn(List.of(event1, event2));

        CompletableFuture<SendResult<Object, Object>> okFuture = CompletableFuture.completedFuture(null);
        CompletableFuture<SendResult<Object, Object>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Kafka unavailable"));

        when(kafkaTemplate.send(eq(KafkaTopics.COURSE_SECTION_EVENTS), eq("10"), any(ClassSectionUpsertedEvent.class)))
                .thenReturn(okFuture)
                .thenReturn(failedFuture);

        int count = outboxPoller.pollAndPublishBatch();

        assertThat(count).isEqualTo(1);
        assertThat(event1.getPublishedAt()).isNotNull();
        assertThat(event2.getPublishedAt()).isNull();
        verify(outboxEventRepository).save(event1);
        verify(outboxEventRepository, never()).save(event2);
    }
}
