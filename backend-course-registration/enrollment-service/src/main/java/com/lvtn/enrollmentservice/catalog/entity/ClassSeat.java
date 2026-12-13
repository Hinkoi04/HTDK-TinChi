package com.lvtn.enrollmentservice.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// Thực thể bản sao lớp học phần và bộ đếm ghế trong enrollment_db
@Entity
@Table(name = "class_seats")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassSeat {

    @Id
    @Column(name = "class_section_id", nullable = false)
    private Long classSectionId;

    @Column(name = "semester_code", nullable = false, length = 20)
    private String semesterCode;

    @Column(name = "subject_code", nullable = false, length = 20)
    private String subjectCode;

    @Column(name = "subject_name", nullable = false, length = 100)
    private String subjectName;

    @Column(name = "max_seats", nullable = false)
    private Integer maxSeats;

    @Column(name = "available_seats", nullable = false)
    private Integer availableSeats;

    @Column(name = "source_version", nullable = false)
    private Long sourceVersion;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
