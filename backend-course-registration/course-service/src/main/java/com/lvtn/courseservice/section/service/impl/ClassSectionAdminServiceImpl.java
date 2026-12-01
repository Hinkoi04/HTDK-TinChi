package com.lvtn.courseservice.section.service.impl;

import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.audit.service.AdminAuditService;
import com.lvtn.courseservice.outbox.service.OutboxService;
import com.lvtn.courseservice.section.dto.*;
import com.lvtn.courseservice.section.entity.ClassSchedule;
import com.lvtn.courseservice.section.entity.ClassSection;
import com.lvtn.courseservice.section.repository.ClassSectionRepository;
import com.lvtn.courseservice.section.service.ClassSectionAdminService;
import com.lvtn.courseservice.semester.entity.Semester;
import com.lvtn.courseservice.semester.repository.SemesterRepository;
import com.lvtn.courseservice.subject.entity.Subject;
import com.lvtn.courseservice.subject.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Cài đặt nghiệp vụ Admin quản lý lớp học phần với Audit DIRECT và Outbox trong cùng 1 transaction
@Service
@RequiredArgsConstructor
public class ClassSectionAdminServiceImpl implements ClassSectionAdminService {

    private static final String TARGET_TYPE_CLASS_SECTION = "CLASS_SECTION";

    private final ClassSectionRepository classSectionRepository;
    private final SubjectRepository subjectRepository;
    private final SemesterRepository semesterRepository;
    private final AdminAuditService adminAuditService;
    private final OutboxService outboxService;

    @Override
    @Transactional
    public ClassSectionResponse createSection(
            CreateClassSectionRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    ) {
        validateReason(request.reason());
        List<ClassSchedule> scheduleEntities = buildAndValidateSchedules(request.schedules());

        Subject subject = subjectRepository.findById(request.subjectCode().trim())
                .orElseThrow(() -> new AppException(ErrorCode.SUBJECT_NOT_FOUND));
        Semester semester = semesterRepository.findById(request.semesterCode().trim())
                .orElseThrow(() -> new AppException(ErrorCode.SEMESTER_NOT_FOUND));

        ClassSection section = ClassSection.builder()
                .subject(subject)
                .semester(semester)
                .lecturerId(request.lecturerId().trim())
                .room(normalizeNullable(request.room()))
                .maxSeats(request.maxSeats())
                .version(1L)
                .build();
        section.replaceSchedules(scheduleEntities);

        ClassSection saved = classSectionRepository.saveAndFlush(section);
        ClassSectionResponse after = ClassSectionResponse.from(saved);

        recordAuditAndOutbox(
                saved,
                "CREATE_CLASS_SECTION",
                null,
                after,
                request.reason(),
                adminUserId,
                adminUsername,
                correlationId
        );
        return after;
    }

    @Override
    @Transactional
    public ClassSectionResponse updateSection(
            Long sectionId,
            UpdateClassSectionRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    ) {
        validateReason(request.reason());
        List<ClassSchedule> newSchedules = buildAndValidateSchedules(request.schedules());

        ClassSection section = loadSectionForUpdate(sectionId);
        ClassSectionResponse before = ClassSectionResponse.from(section);

        section.setLecturerId(request.lecturerId().trim());
        section.setRoom(normalizeNullable(request.room()));
        section.setMaxSeats(request.maxSeats());
        section.incrementVersion();

        // Flush orphan deletions trước khi insert lịch mới để tránh xung đột uk_section_slot
        section.getSchedules().clear();
        classSectionRepository.flush();
        section.replaceSchedules(newSchedules);

        ClassSection saved = classSectionRepository.saveAndFlush(section);
        ClassSectionResponse after = ClassSectionResponse.from(saved);

        recordAuditAndOutbox(
                saved,
                "UPDATE_CLASS_SECTION",
                before,
                after,
                request.reason(),
                adminUserId,
                adminUsername,
                correlationId
        );
        return after;
    }

    @Override
    @Transactional
    public ClassSectionResponse updateMaxSeats(
            Long sectionId,
            UpdateMaxSeatsRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    ) {
        validateReason(request.reason());

        ClassSection section = loadSectionForUpdate(sectionId);
        ClassSectionResponse before = ClassSectionResponse.from(section);

        section.setMaxSeats(request.maxSeats());
        section.incrementVersion();

        ClassSection saved = classSectionRepository.saveAndFlush(section);
        ClassSectionResponse after = ClassSectionResponse.from(saved);

        recordAuditAndOutbox(
                saved,
                "UPDATE_MAX_SEATS",
                before,
                after,
                request.reason(),
                adminUserId,
                adminUsername,
                correlationId
        );
        return after;
    }

    @Override
    @Transactional
    public ClassSectionResponse updateSchedules(
            Long sectionId,
            UpdateSchedulesRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    ) {
        validateReason(request.reason());
        List<ClassSchedule> newSchedules = buildAndValidateSchedules(request.schedules());

        ClassSection section = loadSectionForUpdate(sectionId);
        ClassSectionResponse before = ClassSectionResponse.from(section);

        section.incrementVersion();
        section.getSchedules().clear();
        classSectionRepository.flush();
        section.replaceSchedules(newSchedules);

        ClassSection saved = classSectionRepository.saveAndFlush(section);
        ClassSectionResponse after = ClassSectionResponse.from(saved);

        recordAuditAndOutbox(
                saved,
                "UPDATE_SCHEDULES",
                before,
                after,
                request.reason(),
                adminUserId,
                adminUsername,
                correlationId
        );
        return after;
    }

    private ClassSection loadSectionForUpdate(Long sectionId) {
        return classSectionRepository.findByIdWithDetails(sectionId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_SECTION_NOT_FOUND));
    }

    private void recordAuditAndOutbox(
            ClassSection savedSection,
            String action,
            ClassSectionResponse before,
            ClassSectionResponse after,
            String reason,
            Long adminUserId,
            String adminUsername,
            String correlationId
    ) {
        adminAuditService.recordDirectAction(
                correlationId,
                adminUserId,
                adminUsername,
                action,
                TARGET_TYPE_CLASS_SECTION,
                String.valueOf(savedSection.getId()),
                reason,
                before,
                after
        );
        outboxService.enqueueClassSectionUpserted(savedSection);
    }

    private void validateReason(String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Lý do thay đổi không được để trống.");
        }
    }

    private List<ClassSchedule> buildAndValidateSchedules(List<ScheduleSlotDto> slotDtos) {
        if (slotDtos == null || slotDtos.isEmpty()) {
            return List.of();
        }

        List<ScheduleSlotDto> sorted = slotDtos.stream()
                .sorted(Comparator.comparing(ScheduleSlotDto::dayOfWeek)
                        .thenComparing(ScheduleSlotDto::startPeriod))
                .toList();

        List<ClassSchedule> result = new ArrayList<>(sorted.size());
        ScheduleSlotDto previous = null;

        for (ScheduleSlotDto slot : sorted) {
            if (slot.startPeriod() > slot.endPeriod()) {
                throw new AppException(ErrorCode.VALIDATION_ERROR,
                        "Tiết bắt đầu (" + slot.startPeriod() + ") không được lớn hơn tiết kết thúc (" + slot.endPeriod() + ").");
            }
            if (previous != null
                    && previous.dayOfWeek().equals(slot.dayOfWeek())
                    && previous.endPeriod() >= slot.startPeriod()) {
                throw new AppException(ErrorCode.VALIDATION_ERROR,
                        "Lịch học bị trùng khung giờ trong cùng thứ " + slot.dayOfWeek() + ".");
            }
            previous = slot;

            result.add(ClassSchedule.builder()
                    .dayOfWeek(slot.dayOfWeek())
                    .startPeriod(slot.startPeriod())
                    .endPeriod(slot.endPeriod())
                    .build());
        }
        return result;
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
