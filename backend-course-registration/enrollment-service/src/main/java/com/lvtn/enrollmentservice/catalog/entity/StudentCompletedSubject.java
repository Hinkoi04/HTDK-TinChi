package com.lvtn.enrollmentservice.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

// Thực thể kết quả các môn học đã hoàn thành của sinh viên trong enrollment_db
@Entity
@Table(name = "student_completed_subjects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentCompletedSubject {

    @EmbeddedId
    private StudentCompletedSubjectId id;

    @Column(name = "passed", nullable = false)
    @Builder.Default
    private Boolean passed = true;
}
