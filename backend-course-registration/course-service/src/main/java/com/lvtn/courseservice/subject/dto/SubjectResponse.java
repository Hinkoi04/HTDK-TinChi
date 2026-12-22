package com.lvtn.courseservice.subject.dto;

import com.lvtn.courseservice.subject.entity.Subject;

// DTO thông tin môn học
public record SubjectResponse(
        String subjectCode,
        String subjectName,
        Integer credits
) {
    public static SubjectResponse from(Subject subject) {
        return new SubjectResponse(
                subject.getSubjectCode(),
                subject.getSubjectName(),
                subject.getCredits()
        );
    }
}
