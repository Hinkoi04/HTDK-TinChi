package com.lvtn.courseservice.section.dto;

import com.lvtn.courseservice.section.entity.ClassSchedule;
import com.lvtn.courseservice.section.entity.ClassSection;

import java.util.Comparator;
import java.util.List;

// DTO trả về thông tin lớp học phần kèm lịch học
public record ClassSectionResponse(
        Long id,
        String subjectCode,
        String subjectName,
        Integer credits,
        String semesterCode,
        String lecturerId,
        String room,
        Integer maxSeats,
        Long version,
        List<ScheduleSlotDto> schedules
) {
    public static ClassSectionResponse from(ClassSection section) {
        List<ScheduleSlotDto> scheduleDtos = section.getSchedules().stream()
                .sorted(Comparator.comparing(ClassSchedule::getDayOfWeek)
                        .thenComparing(ClassSchedule::getStartPeriod))
                .map(ScheduleSlotDto::from)
                .toList();

        return new ClassSectionResponse(
                section.getId(),
                section.getSubject().getSubjectCode(),
                section.getSubject().getSubjectName(),
                section.getSubject().getCredits(),
                section.getSemester().getSemesterCode(),
                section.getLecturerId(),
                section.getRoom(),
                section.getMaxSeats(),
                section.getVersion(),
                scheduleDtos
        );
    }
}
