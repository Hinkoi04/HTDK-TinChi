package com.lvtn.enrollmentservice.catalog.service;

import com.lvtn.common.event.ClassSectionUpsertedEvent;
import com.lvtn.common.event.KafkaTopics;
import com.lvtn.common.event.ScheduleSlot;
import com.lvtn.enrollmentservice.catalog.entity.ClassScheduleSnapshot;
import com.lvtn.enrollmentservice.catalog.entity.ClassSeat;
import com.lvtn.enrollmentservice.catalog.repository.ClassScheduleSnapshotRepository;
import com.lvtn.enrollmentservice.catalog.repository.ClassSeatRepository;
import com.lvtn.enrollmentservice.catalog.service.impl.CatalogSyncServiceImpl;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessage;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessageStatus;
import com.lvtn.enrollmentservice.dlq.repository.FailedMessageRepository;
import com.lvtn.enrollmentservice.enrollment.entity.StudentEnrollmentStatus;
import com.lvtn.enrollmentservice.enrollment.repository.StudentEnrollmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogSyncServiceTest {

    @Mock
    private ClassSeatRepository classSeatRepository;
    @Mock
    private ClassScheduleSnapshotRepository scheduleSnapshotRepository;
    @Mock
    private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock
    private FailedMessageRepository failedMessageRepository;

    @InjectMocks
    private CatalogSyncServiceImpl catalogSyncService;

    @Test
    void syncClassSection_newSection_createsSeatAndSchedules() {
        ClassSectionUpsertedEvent event = new ClassSectionUpsertedEvent(
                10L, "CS101", "Nhap mon lap trinh", "2026_HK1", 60, 1L,
                List.of(new ScheduleSlot(2, 1, 3))
        );

        when(classSeatRepository.findById(10L)).thenReturn(Optional.empty());
        when(studentEnrollmentRepository.countByClassSectionIdAndStatus(10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(0L);

        catalogSyncService.syncClassSection(event, 0, 5L);

        ArgumentCaptor<ClassSeat> seatCaptor = ArgumentCaptor.forClass(ClassSeat.class);
        verify(classSeatRepository).save(seatCaptor.capture());
        ClassSeat saved = seatCaptor.getValue();
        assertThat(saved.getClassSectionId()).isEqualTo(10L);
        assertThat(saved.getMaxSeats()).isEqualTo(60);
        assertThat(saved.getAvailableSeats()).isEqualTo(60);
        assertThat(saved.getSourceVersion()).isEqualTo(1L);

        verify(scheduleSnapshotRepository).deleteByIdClassSectionId(10L);
        verify(scheduleSnapshotRepository).flush();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ClassScheduleSnapshot>> schedCaptor = ArgumentCaptor.forClass(List.class);
        verify(scheduleSnapshotRepository).saveAll(schedCaptor.capture());
        assertThat(schedCaptor.getValue()).hasSize(1);
        verifyNoInteractions(failedMessageRepository);
    }

    @Test
    void syncClassSection_staleOrDuplicateVersion_isIgnored() {
        ClassSectionUpsertedEvent staleEvent = new ClassSectionUpsertedEvent(
                10L, "CS101", "Nhap mon lap trinh", "2026_HK1", 60, 2L, List.of()
        );
        ClassSeat existing = ClassSeat.builder()
                .classSectionId(10L)
                .maxSeats(80)
                .availableSeats(50)
                .sourceVersion(2L)
                .build();

        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(existing));

        catalogSyncService.syncClassSection(staleEvent, 0, 6L);

        verify(classSeatRepository, never()).save(any());
        verifyNoInteractions(scheduleSnapshotRepository, studentEnrollmentRepository, failedMessageRepository);
    }

    @Test
    void syncClassSection_newerVersion_recomputesAvailableSeatsFromActiveEnrollments() {
        ClassSectionUpsertedEvent event = new ClassSectionUpsertedEvent(
                10L, "CS101", "Nhap mon lap trinh", "2026_HK1", 80, 3L,
                List.of(new ScheduleSlot(4, 4, 6))
        );
        ClassSeat existing = ClassSeat.builder()
                .classSectionId(10L)
                .maxSeats(60)
                .availableSeats(40)
                .sourceVersion(2L)
                .build();

        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(studentEnrollmentRepository.countByClassSectionIdAndStatus(10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(20L);

        catalogSyncService.syncClassSection(event, 0, 7L);

        assertThat(existing.getMaxSeats()).isEqualTo(80);
        assertThat(existing.getAvailableSeats()).isEqualTo(60);
        assertThat(existing.getSourceVersion()).isEqualTo(3L);
        verify(classSeatRepository).save(existing);
        verify(scheduleSnapshotRepository).saveAll(anyList());
    }

    @Test
    void syncClassSection_maxSeatsLessThanActiveEnrollments_routesToDlq() {
        ClassSectionUpsertedEvent event = new ClassSectionUpsertedEvent(
                10L, "CS101", "Nhap mon lap trinh", "2026_HK1", 15, 4L, List.of()
        );
        ClassSeat existing = ClassSeat.builder()
                .classSectionId(10L)
                .maxSeats(60)
                .availableSeats(40)
                .sourceVersion(3L)
                .build();

        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(studentEnrollmentRepository.countByClassSectionIdAndStatus(10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(20L);
        when(failedMessageRepository.existsByRequestId(any())).thenReturn(false);

        catalogSyncService.syncClassSection(event, 1, 99L);

        verify(classSeatRepository, never()).save(any());
        verify(scheduleSnapshotRepository, never()).saveAll(anyList());

        ArgumentCaptor<FailedMessage> dlqCaptor = ArgumentCaptor.forClass(FailedMessage.class);
        verify(failedMessageRepository).save(dlqCaptor.capture());
        FailedMessage dlq = dlqCaptor.getValue();
        assertThat(dlq.getTopic()).isEqualTo(KafkaTopics.COURSE_SECTION_EVENTS);
        assertThat(dlq.getStatus()).isEqualTo(FailedMessageStatus.OPEN);
        assertThat(dlq.getKafkaPartition()).isEqualTo(1);
        assertThat(dlq.getKafkaOffset()).isEqualTo(99L);
        assertThat(dlq.getRequestId()).hasSize(36);
    }
}
