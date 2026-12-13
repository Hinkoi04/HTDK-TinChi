package com.lvtn.enrollmentservice.enrollment.service;

import com.lvtn.common.event.EnrollmentActionType;
import com.lvtn.common.event.EnrollmentCommandEvent;
import com.lvtn.common.event.OutboxShardUtils;
import com.lvtn.common.event.RequestSource;
import com.lvtn.enrollmentservice.audit.entity.AdminAuditLog;
import com.lvtn.enrollmentservice.audit.entity.AuditPhase;
import com.lvtn.enrollmentservice.audit.repository.AdminAuditLogRepository;
import com.lvtn.enrollmentservice.catalog.entity.*;
import com.lvtn.enrollmentservice.catalog.repository.ClassScheduleSnapshotRepository;
import com.lvtn.enrollmentservice.catalog.repository.ClassSeatRepository;
import com.lvtn.enrollmentservice.catalog.repository.StudentCompletedSubjectRepository;
import com.lvtn.enrollmentservice.catalog.repository.SubjectPrerequisiteSnapshotRepository;
import com.lvtn.enrollmentservice.enrollment.entity.*;
import com.lvtn.enrollmentservice.enrollment.repository.EnrollmentRequestRepository;
import com.lvtn.enrollmentservice.enrollment.repository.StudentEnrollmentRepository;
import com.lvtn.enrollmentservice.enrollment.repository.StudentSemesterLockRepository;
import com.lvtn.enrollmentservice.enrollment.service.impl.SeatAllocationServiceImpl;
import com.lvtn.enrollmentservice.outbox.entity.OutboxEvent;
import com.lvtn.enrollmentservice.outbox.repository.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeatAllocationServiceTest {

    @Mock
    private EnrollmentRequestRepository enrollmentRequestRepository;
    @Mock
    private StudentSemesterLockRepository studentSemesterLockRepository;
    @Mock
    private ClassSeatRepository classSeatRepository;
    @Mock
    private ClassScheduleSnapshotRepository scheduleSnapshotRepository;
    @Mock
    private SubjectPrerequisiteSnapshotRepository prerequisiteSnapshotRepository;
    @Mock
    private StudentCompletedSubjectRepository completedSubjectRepository;
    @Mock
    private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Mock
    private AdminAuditLogRepository adminAuditLogRepository;

    @InjectMocks
    private SeatAllocationServiceImpl seatAllocationService;

    private ClassSeat classSeat;
    private StudentSemesterLock semesterLock;

    @BeforeEach
    void setUp() {
        classSeat = ClassSeat.builder()
                .classSectionId(10L)
                .semesterCode("2026_HK1")
                .subjectCode("CS102")
                .subjectName("Cau truc du lieu")
                .maxSeats(60)
                .availableSeats(10)
                .sourceVersion(1L)
                .build();
        semesterLock = new StudentSemesterLock(new StudentSemesterLockId("SV001", "2026_HK1"));
    }

    @Test
    void processCommand_duplicateRequestId_skipsIdempotently() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forStudentEnroll("req-1", "SV001", 10L, "2026_HK1", 2L);
        when(enrollmentRequestRepository.existsByRequestId("req-1")).thenReturn(true);

        seatAllocationService.processCommand(event, 0, 1L, 1);

        verifyNoInteractions(studentSemesterLockRepository, classSeatRepository, studentEnrollmentRepository, outboxEventRepository);
    }

    @Test
    void processCommand_studentEnrollSuccess_locksStudentBeforeDecrementingSeatAndWritesOutbox() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forStudentEnroll("req-2", "SV001", 10L, "2026_HK1", 2L);

        when(enrollmentRequestRepository.existsByRequestId("req-2")).thenReturn(false);
        when(studentSemesterLockRepository.findByIdForUpdate(new StudentSemesterLockId("SV001", "2026_HK1")))
                .thenReturn(Optional.of(semesterLock));
        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(classSeat));
        when(studentEnrollmentRepository.findByStudentIdAndClassSectionIdAndStatus("SV001", 10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(studentEnrollmentRepository.existsByStudentIdAndSemesterCodeAndSubjectCodeAndStatus("SV001", "2026_HK1", "CS102", StudentEnrollmentStatus.ACTIVE))
                .thenReturn(false);
        when(prerequisiteSnapshotRepository.findByIdSubjectCode("CS102")).thenReturn(List.of());
        when(scheduleSnapshotRepository.findByIdClassSectionId(10L)).thenReturn(List.of());
        when(classSeatRepository.decrementAvailableSeats(10L)).thenReturn(1);

        seatAllocationService.processCommand(event, 0, 10L, 1);

        // Kiểm tra thứ tự khóa chống Deadlock: khóa student_semester_locks trước khi trừ ghế
        InOrder inOrder = inOrder(studentSemesterLockRepository, classSeatRepository);
        inOrder.verify(studentSemesterLockRepository).findByIdForUpdate(new StudentSemesterLockId("SV001", "2026_HK1"));
        inOrder.verify(classSeatRepository).decrementAvailableSeats(10L);

        verify(studentEnrollmentRepository).save(any(StudentEnrollment.class));

        ArgumentCaptor<EnrollmentRequest> reqCaptor = ArgumentCaptor.forClass(EnrollmentRequest.class);
        verify(enrollmentRequestRepository).save(reqCaptor.capture());
        assertThat(reqCaptor.getValue().getStatus()).isEqualTo(EnrollmentRequestStatus.SUCCESS);

        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository).save(outboxCaptor.capture());
        assertThat(outboxCaptor.getValue().getShardId()).isEqualTo(OutboxShardUtils.calculateShardId("req-2"));
        verifyNoInteractions(adminAuditLogRepository);
    }

    @Test
    void processCommand_classFull_recordsFailedRequestAndOutbox() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forStudentEnroll("req-3", "SV001", 10L, "2026_HK1", 2L);

        when(enrollmentRequestRepository.existsByRequestId("req-3")).thenReturn(false);
        when(studentSemesterLockRepository.findByIdForUpdate(any())).thenReturn(Optional.of(semesterLock));
        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(classSeat));
        when(studentEnrollmentRepository.findByStudentIdAndClassSectionIdAndStatus("SV001", 10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(studentEnrollmentRepository.existsByStudentIdAndSemesterCodeAndSubjectCodeAndStatus("SV001", "2026_HK1", "CS102", StudentEnrollmentStatus.ACTIVE))
                .thenReturn(false);
        when(prerequisiteSnapshotRepository.findByIdSubjectCode("CS102")).thenReturn(List.of());
        when(scheduleSnapshotRepository.findByIdClassSectionId(10L)).thenReturn(List.of());
        when(classSeatRepository.decrementAvailableSeats(10L)).thenReturn(0);

        seatAllocationService.processCommand(event, 0, 11L, 1);

        verify(studentEnrollmentRepository, never()).save(any());
        ArgumentCaptor<EnrollmentRequest> reqCaptor = ArgumentCaptor.forClass(EnrollmentRequest.class);
        verify(enrollmentRequestRepository).save(reqCaptor.capture());
        assertThat(reqCaptor.getValue().getStatus()).isEqualTo(EnrollmentRequestStatus.FAILED);
        assertThat(reqCaptor.getValue().getFailureCode()).isEqualTo("CLASS_FULL");
        verify(outboxEventRepository).save(any(OutboxEvent.class));
    }

    @Test
    void processCommand_scheduleConflict_recordsScheduleConflict() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forStudentEnroll("req-4", "SV001", 10L, "2026_HK1", 2L);

        when(enrollmentRequestRepository.existsByRequestId("req-4")).thenReturn(false);
        when(studentSemesterLockRepository.findByIdForUpdate(any())).thenReturn(Optional.of(semesterLock));
        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(classSeat));
        when(studentEnrollmentRepository.findByStudentIdAndClassSectionIdAndStatus("SV001", 10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(studentEnrollmentRepository.existsByStudentIdAndSemesterCodeAndSubjectCodeAndStatus("SV001", "2026_HK1", "CS102", StudentEnrollmentStatus.ACTIVE))
                .thenReturn(false);
        when(prerequisiteSnapshotRepository.findByIdSubjectCode("CS102")).thenReturn(List.of());

        when(scheduleSnapshotRepository.findByIdClassSectionId(10L)).thenReturn(List.of(
                new ClassScheduleSnapshot(new ClassScheduleSnapshotId(10L, 2, 1), 3)
        ));
        when(studentEnrollmentRepository.findByStudentIdAndSemesterCodeAndStatus("SV001", "2026_HK1", StudentEnrollmentStatus.ACTIVE))
                .thenReturn(List.of(StudentEnrollment.builder().classSectionId(99L).build()));
        when(scheduleSnapshotRepository.findByIdClassSectionIdIn(List.of(99L))).thenReturn(List.of(
                new ClassScheduleSnapshot(new ClassScheduleSnapshotId(99L, 2, 2), 4)
        ));

        seatAllocationService.processCommand(event, 0, 12L, 1);

        verify(classSeatRepository, never()).decrementAvailableSeats(any());
        ArgumentCaptor<EnrollmentRequest> reqCaptor = ArgumentCaptor.forClass(EnrollmentRequest.class);
        verify(enrollmentRequestRepository).save(reqCaptor.capture());
        assertThat(reqCaptor.getValue().getFailureCode()).isEqualTo("SCHEDULE_CONFLICT");
    }

    @Test
    void processCommand_adminOverride_bypassesPrereqAndScheduleAndWritesAuditLog() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forAdminEnroll(
                "req-5", "SV001", 10L, "2026_HK1", 1L, true, true, "Dac cach tot nghiep"
        );

        when(enrollmentRequestRepository.existsByRequestId("req-5")).thenReturn(false);
        when(studentSemesterLockRepository.findByIdForUpdate(any())).thenReturn(Optional.of(semesterLock));
        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(classSeat));
        when(studentEnrollmentRepository.findByStudentIdAndClassSectionIdAndStatus("SV001", 10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(studentEnrollmentRepository.existsByStudentIdAndSemesterCodeAndSubjectCodeAndStatus("SV001", "2026_HK1", "CS102", StudentEnrollmentStatus.ACTIVE))
                .thenReturn(false);
        when(classSeatRepository.decrementAvailableSeats(10L)).thenReturn(1);

        seatAllocationService.processCommand(event, 0, 13L, 1);

        verifyNoInteractions(prerequisiteSnapshotRepository, scheduleSnapshotRepository);
        verify(studentEnrollmentRepository).save(any(StudentEnrollment.class));

        ArgumentCaptor<AdminAuditLog> auditCaptor = ArgumentCaptor.forClass(AdminAuditLog.class);
        verify(adminAuditLogRepository).save(auditCaptor.capture());
        assertThat(auditCaptor.getValue().getPhase()).isEqualTo(AuditPhase.SUCCEEDED);
        assertThat(auditCaptor.getValue().getCorrelationId()).isEqualTo("req-5");
        assertThat(auditCaptor.getValue().getReason()).isEqualTo("Dac cach tot nghiep");
    }

    @Test
    void processCommand_cancelActive_marksCancelledAndIncrementsSeat() {
        EnrollmentCommandEvent event = EnrollmentCommandEvent.forStudentCancel(
                "req-6", "SV001", 10L, "2026_HK1", 2L, "Khong phu hop"
        );
        StudentEnrollment active = StudentEnrollment.builder()
                .id(50L)
                .studentId("SV001")
                .classSectionId(10L)
                .semesterCode("2026_HK1")
                .status(StudentEnrollmentStatus.ACTIVE)
                .build();

        when(enrollmentRequestRepository.existsByRequestId("req-6")).thenReturn(false);
        when(studentSemesterLockRepository.findByIdForUpdate(any())).thenReturn(Optional.of(semesterLock));
        when(classSeatRepository.findById(10L)).thenReturn(Optional.of(classSeat));
        when(studentEnrollmentRepository.findByStudentIdAndClassSectionIdAndStatus("SV001", 10L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.of(active));

        seatAllocationService.processCommand(event, 0, 14L, 1);

        assertThat(active.getStatus()).isEqualTo(StudentEnrollmentStatus.CANCELLED);
        verify(classSeatRepository).incrementAvailableSeats(10L);
        ArgumentCaptor<EnrollmentRequest> reqCaptor = ArgumentCaptor.forClass(EnrollmentRequest.class);
        verify(enrollmentRequestRepository).save(reqCaptor.capture());
        assertThat(reqCaptor.getValue().getStatus()).isEqualTo(EnrollmentRequestStatus.SUCCESS);
    }
}
