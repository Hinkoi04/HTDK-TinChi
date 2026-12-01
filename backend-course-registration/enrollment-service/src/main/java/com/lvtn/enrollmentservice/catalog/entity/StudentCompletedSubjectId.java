package com.lvtn.enrollmentservice.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

// Khóa chính ghép cho bảng student_completed_subjects
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class StudentCompletedSubjectId implements Serializable {

    @Column(name = "student_id", nullable = false, length = 50)
    private String studentId;

    @Column(name = "subject_code", nullable = false, length = 20)
    private String subjectCode;
}
