package com.lvtn.enrollmentservice.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

// Khóa chính ghép cho bảng student_semester_locks
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class StudentSemesterLockId implements Serializable {

    @Column(name = "student_id", nullable = false, length = 50)
    private String studentId;

    @Column(name = "semester_code", nullable = false, length = 20)
    private String semesterCode;
}
