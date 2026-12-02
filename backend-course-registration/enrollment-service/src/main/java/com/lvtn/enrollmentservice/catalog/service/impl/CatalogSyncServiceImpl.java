package com.lvtn.enrollmentservice.catalog.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.ClassSectionUpsertedEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.common.event.ScheduleSlot;
import com.lvtn.enrollmentservice.catalog.entity.ClassScheduleSnapshot;
import com.lvtn.enrollmentservice.catalog.entity.ClassScheduleSnapshotId;
import com.lvtn.enrollmentservice.catalog.entity.ClassSeat;
import com.lvtn.enrollmentservice.catalog.repository.ClassScheduleSnapshotRepository;
import com.lvtn.enrollmentservice.catalog.repository.ClassSeatRepository;
import com.lvtn.enrollmentservice.catalog.service.CatalogSyncService;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessage;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessageStatus;
import com.lvtn.enrollmentservice.dlq.repository.FailedMessageRepository;
import com.lvtn.enrollmentservice.enrollment.entity.StudentEnrollmentStatus;
import com.lvtn.enrollmentservice.enrollment.repository.StudentEnrollmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Cài đặt đồng bộ replica lớp học phần từ course.section.events (idempotent theo source_version)
@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogSyncServiceImpl implements CatalogSyncService {

    private final ClassSeatRepository classSeatRepository;
    private final ClassScheduleSnapshotRepository scheduleSnapshotRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final FailedMessageRepository failedMessageRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Override
    @Transactional
    public void syncClassSection(ClassSectionUpsertedEvent event, Integer partition, Long offset) {
        Optional<ClassSeat> existingOpt = classSeatRepository.findById(event.sectionId());
        if (existingOpt.isPresent() && event.version() <= existingOpt.get().getSourceVersion()) {
            log.debug("Bỏ qua sự kiện cũ/trùng lặp cho sectionId={} (eventVersion={}, sourceVersion={})",
                    event.sectionId(), event.version(), existingOpt.get().getSourceVersion());
            return;
        }

        long activeEnrollments = studentEnrollmentRepository.countByClassSectionIdAndStatus(
                event.sectionId(),
                StudentEnrollmentStatus.ACTIVE
        );
        long computedAvailable = (long) event.maxSeats() - activeEnrollments;

        // Nếu max_seats mới < số sinh viên đã đăng ký ACTIVE -> đẩy DLQ để Admin xử lý
        if (computedAvailable < 0) {
            String dlqRequestId = buildDeterministicDlqId(event.sectionId(), event.version());
            if (!failedMessageRepository.existsByRequestId(dlqRequestId)) {
                String errorMsg = String.format(
                        "Không thể cập nhật max_seats=%d cho sectionId=%d (version=%d) vì đã có %d sinh viên đăng ký ACTIVE.",
                        event.maxSeats(), event.sectionId(), event.version(), activeEnrollments
                );
                FailedMessage dlq = FailedMessage.builder()
                        .requestId(dlqRequestId)
                        .topic(KafkaTopics.COURSE_SECTION_EVENTS)
                        .kafkaPartition(partition)
                        .kafkaOffset(offset)
                        .payload(serializePayload(event))
                        .errorMessage(errorMsg)
                        .attemptCount(1)
                        .status(FailedMessageStatus.OPEN)
                        .build();
                failedMessageRepository.save(dlq);
                log.warn("{}", errorMsg);
            }
            return;
        }

        ClassSeat seat = existingOpt.orElseGet(() -> ClassSeat.builder()
                .classSectionId(event.sectionId())
                .build());
        seat.setSemesterCode(event.semesterCode());
        seat.setSubjectCode(event.subjectCode());
        seat.setSubjectName(event.subjectName());
        seat.setMaxSeats(event.maxSeats());
        seat.setAvailableSeats((int) computedAvailable);
        seat.setSourceVersion(event.version());
        classSeatRepository.save(seat);

        // Thay thế toàn bộ lịch học snapshot của lớp
        scheduleSnapshotRepository.deleteByIdClassSectionId(event.sectionId());
        scheduleSnapshotRepository.flush();

        List<ClassScheduleSnapshot> snapshots = event.schedules().stream()
                .map(slot -> toSnapshot(event.sectionId(), slot))
                .toList();
        if (!snapshots.isEmpty()) {
            scheduleSnapshotRepository.saveAll(snapshots);
        }
    }

    private ClassScheduleSnapshot toSnapshot(Long sectionId, ScheduleSlot slot) {
        return ClassScheduleSnapshot.builder()
                .id(new ClassScheduleSnapshotId(sectionId, slot.dayOfWeek(), slot.startPeriod()))
                .endPeriod(slot.endPeriod())
                .build();
    }

    private String buildDeterministicDlqId(Long sectionId, Long version) {
        String key = "course-section-" + sectionId + "-v" + version;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String serializePayload(ClassSectionUpsertedEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể tuần tự hóa ClassSectionUpsertedEvent sang JSON.", e);
        }
    }
}
