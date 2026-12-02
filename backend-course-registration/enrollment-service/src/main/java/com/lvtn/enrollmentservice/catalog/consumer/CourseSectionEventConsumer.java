package com.lvtn.enrollmentservice.catalog.consumer;

import com.lvtn.common.event.ClassSectionUpsertedEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.enrollmentservice.catalog.service.CatalogSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

// Consumer lắng nghe course.section.events để đồng bộ replica lớp học phần và lịch học
@Slf4j
@Component
@RequiredArgsConstructor
public class CourseSectionEventConsumer {

    private final CatalogSyncService catalogSyncService;

    @KafkaListener(
            topics = KafkaTopics.COURSE_SECTION_EVENTS,
            groupId = "${spring.kafka.consumer.group-id:enrollment-group}"
    )
    public void onClassSectionUpserted(
            ClassSectionUpsertedEvent event,
            @Header(name = KafkaHeaders.RECEIVED_PARTITION, required = false) Integer partition,
            @Header(name = KafkaHeaders.OFFSET, required = false) Long offset,
            Acknowledgment acknowledgment
    ) {
        if (event == null) {
            acknowledgment.acknowledge();
            return;
        }
        catalogSyncService.syncClassSection(event, partition, offset);
        acknowledgment.acknowledge();
    }
}
