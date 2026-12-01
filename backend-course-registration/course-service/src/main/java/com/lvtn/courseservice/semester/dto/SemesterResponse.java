package com.lvtn.courseservice.semester.dto;

import com.lvtn.courseservice.semester.entity.Semester;

import java.time.LocalDateTime;

// DTO trả về thông tin học kỳ
public record SemesterResponse(
        String semesterCode,
        String semesterName,
        LocalDateTime registrationOpenAt,
        LocalDateTime registrationCloseAt,
        boolean registrationOpen
) {
    public static SemesterResponse from(Semester semester, LocalDateTime now) {
        return new SemesterResponse(
                semester.getSemesterCode(),
                semester.getSemesterName(),
                semester.getRegistrationOpenAt(),
                semester.getRegistrationCloseAt(),
                semester.isRegistrationOpen(now)
        );
    }
}
