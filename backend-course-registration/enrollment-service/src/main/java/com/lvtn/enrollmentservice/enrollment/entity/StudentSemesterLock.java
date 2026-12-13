package com.lvtn.enrollmentservice.enrollment.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

// Thực thể khóa tuần tự hóa theo sinh viên và học kỳ (SELECT ... FOR UPDATE) trong enrollment_db
@Entity
@Table(name = "student_semester_locks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSemesterLock {

    @EmbeddedId
    private StudentSemesterLockId id;
}
