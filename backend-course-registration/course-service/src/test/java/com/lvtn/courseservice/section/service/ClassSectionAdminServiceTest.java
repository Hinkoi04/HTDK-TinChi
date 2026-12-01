package com.lvtn.courseservice.section.service;

import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.audit.service.AdminAuditService;
import com.lvtn.courseservice.outbox.service.OutboxService;
import com.lvtn.courseservice.section.dto.*;
import com.lvtn.courseservice.section.entity.ClassSchedule;
import com.lvtn.courseservice.section.entity.ClassSection;
import com.lvtn.courseservice.section.repository.ClassSectionRepository;
import com.lvtn.courseservice.section.service.impl.ClassSectionAdminServiceImpl;
import com.lvtn.courseservice.semester.entity.Semester;
import com.lvtn.courseservice.semester.repository.SemesterRepository;
import com.lvtn.courseservice.subject.entity.Subject;
import com.lvtn.courseservice.subject.repository.SubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClassSectionAdminServiceTest {

    @Mock
    private ClassSectionRepository classSectionRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private SemesterRepository semesterRepository;
    @Mock
    private AdminAuditService adminAuditService;
    @Mock
    private OutboxService outboxService;

    @InjectMocks
    private ClassSectionAdminServiceImpl adminService;

    private Subject subject;
    private Semester semester;

    @BeforeEach
    void setUp() {
        subject = Subject.builder()
                .subjectCode("CS101")
                .subjectName("Nhap mon lap trinh")
                .credits(3)
                .build();
        semester = Semester.builder()
                .semesterCode("2026_HK1")
                .semesterName("Hoc ky 1 2026")
                .registrationOpenAt(LocalDateTime.now().minusDays(1))
                .registrationCloseAt(LocalDateTime.now().plusDays(7))
                .build();
    }

    @Test
    void createSection_savesSectionAuditAndOutboxInTransaction() {
        CreateClassSectionRequest request = new CreateClassSectionRequest(
                "CS101",
                "2026_HK1",
                "GV001",
                "A101",
                60,
                List.of(new ScheduleSlotDto(2, 1, 3)),
                "Mo lop hoc phan moi"
        );

        when(subjectRepository.findById("CS101")).thenReturn(Optional.of(subject));
        when(semesterRepository.findById("2026_HK1")).thenReturn(Optional.of(semester));
        when(classSectionRepository.saveAndFlush(any(ClassSection.class))).thenAnswer(inv -> {
            ClassSection cs = inv.getArgument(0);
            cs.setId(10L);
            return cs;
        });

        ClassSectionResponse response = adminService.createSection(request, 1L, "admin1", "corr-1");

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.version()).isEqualTo(1L);
        assertThat(response.maxSeats()).isEqualTo(60);
        assertThat(response.schedules()).hasSize(1);

        verify(adminAuditService).recordDirectAction(
                eq("corr-1"), eq(1L), eq("admin1"),
                eq("CREATE_CLASS_SECTION"), eq("CLASS_SECTION"), eq("10"),
                eq("Mo lop hoc phan moi"), isNull(), any(ClassSectionResponse.class)
        );
        verify(outboxService).enqueueClassSectionUpserted(any(ClassSection.class));
    }

    @Test
    void updateMaxSeats_incrementsVersionAndWritesAuditAndOutbox() {
        ClassSection existing = ClassSection.builder()
                .id(10L)
                .subject(subject)
                .semester(semester)
                .lecturerId("GV001")
                .room("A101")
                .maxSeats(60)
                .version(1L)
                .schedules(new ArrayList<>(List.of(
                        ClassSchedule.builder().dayOfWeek(2).startPeriod(1).endPeriod(3).build()
                )))
                .build();

        when(classSectionRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(existing));
        when(classSectionRepository.saveAndFlush(any(ClassSection.class))).thenAnswer(inv -> inv.getArgument(0));

        ClassSectionResponse response = adminService.updateMaxSeats(
                10L,
                new UpdateMaxSeatsRequest(80, "Tang chi tieu lop"),
                1L,
                "admin1",
                "corr-2"
        );

        assertThat(response.maxSeats()).isEqualTo(80);
        assertThat(response.version()).isEqualTo(2L);
        verify(adminAuditService).recordDirectAction(
                eq("corr-2"), eq(1L), eq("admin1"),
                eq("UPDATE_MAX_SEATS"), eq("CLASS_SECTION"), eq("10"),
                eq("Tang chi tieu lop"), any(ClassSectionResponse.class), any(ClassSectionResponse.class)
        );
        verify(outboxService).enqueueClassSectionUpserted(existing);
    }

    @Test
    void updateSchedules_incrementsVersionFlushesAndEnqueuesOutbox() {
        ClassSection existing = ClassSection.builder()
                .id(10L)
                .subject(subject)
                .semester(semester)
                .lecturerId("GV001")
                .room("A101")
                .maxSeats(60)
                .version(2L)
                .schedules(new ArrayList<>(List.of(
                        ClassSchedule.builder().dayOfWeek(2).startPeriod(1).endPeriod(3).build()
                )))
                .build();

        when(classSectionRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(existing));
        when(classSectionRepository.saveAndFlush(any(ClassSection.class))).thenAnswer(inv -> inv.getArgument(0));

        ClassSectionResponse response = adminService.updateSchedules(
                10L,
                new UpdateSchedulesRequest(List.of(new ScheduleSlotDto(4, 4, 6)), "Doi lich phong hoc"),
                1L,
                "admin1",
                "corr-3"
        );

        assertThat(response.version()).isEqualTo(3L);
        assertThat(response.schedules()).containsExactly(new ScheduleSlotDto(4, 4, 6));
        verify(classSectionRepository).flush();
        verify(adminAuditService).recordDirectAction(
                eq("corr-3"), eq(1L), eq("admin1"),
                eq("UPDATE_SCHEDULES"), eq("CLASS_SECTION"), eq("10"),
                eq("Doi lich phong hoc"), any(ClassSectionResponse.class), any(ClassSectionResponse.class)
        );
        verify(outboxService).enqueueClassSectionUpserted(existing);
    }

    @Test
    void createSection_blankReason_throwsValidationError() {
        CreateClassSectionRequest request = new CreateClassSectionRequest(
                "CS101", "2026_HK1", "GV001", "A101", 60, List.of(), "   "
        );

        assertThatThrownBy(() -> adminService.createSection(request, 1L, "admin1", "corr-4"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
        verifyNoInteractions(classSectionRepository, adminAuditService, outboxService);
    }

    @Test
    void createSection_overlappingSchedules_throwsValidationError() {
        CreateClassSectionRequest request = new CreateClassSectionRequest(
                "CS101", "2026_HK1", "GV001", "A101", 60,
                List.of(new ScheduleSlotDto(2, 1, 3), new ScheduleSlotDto(2, 3, 5)),
                "Test overlap"
        );

        assertThatThrownBy(() -> adminService.createSection(request, 1L, "admin1", "corr-5"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
        verifyNoInteractions(classSectionRepository, adminAuditService, outboxService);
    }
}
