package com.lvtn.courseservice.outbox.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.ClassSectionUpsertedEvent;
import com.lvtn.common.event.ScheduleSlot;
import com.lvtn.courseservice.outbox.entity.OutboxEvent;
import com.lvtn.courseservice.outbox.repository.OutboxEventRepository;
import com.lvtn.courseservice.outbox.service.OutboxService;
import com.lvtn.courseservice.section.entity.ClassSchedule;
import com.lvtn.courseservice.section.entity.ClassSection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

// Cài đặt ghi sự kiện ClassSectionUpsertedEvent vào bảng outbox_events
@Service
@RequiredArgsConstructor
public class OutboxServiceImpl implements OutboxService {

    private static final String AGGREGATE_TYPE_CLASS_SECTION = "CLASS_SECTION";
    private static final String EVENT_TYPE_CLASS_SECTION_UPSERTED = "ClassSectionUpsertedEvent";

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueueClassSectionUpserted(ClassSection section) {
        List<ScheduleSlot> slots = section.getSchedules().stream()
                .sorted(Comparator.comparing(ClassSchedule::getDayOfWeek)
                        .thenComparing(ClassSchedule::getStartPeriod))
                .map(s -> new ScheduleSlot(s.getDayOfWeek(), s.getStartPeriod(), s.getEndPeriod()))
                .toList();

        ClassSectionUpsertedEvent event = new ClassSectionUpsertedEvent(
                section.getId(),
                section.getSubject().getSubjectCode(),
                section.getSubject().getSubjectName(),
                section.getSemester().getSemesterCode(),
                section.getMaxSeats(),
                section.getVersion(),
                slots
        );

        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể tuần tự hóa ClassSectionUpsertedEvent sang JSON.", e);
        }

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .aggregateType(AGGREGATE_TYPE_CLASS_SECTION)
                .aggregateId(String.valueOf(section.getId()))
                .eventType(EVENT_TYPE_CLASS_SECTION_UPSERTED)
                .payload(payload)
                .build();

        outboxEventRepository.save(outboxEvent);
    }
}
