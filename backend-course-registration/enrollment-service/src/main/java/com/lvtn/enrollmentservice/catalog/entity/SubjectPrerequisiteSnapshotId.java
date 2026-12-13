package com.lvtn.enrollmentservice.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

// Khóa chính ghép cho bảng subject_prerequisite_snapshots
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class SubjectPrerequisiteSnapshotId implements Serializable {

    @Column(name = "subject_code", nullable = false, length = 20)
    private String subjectCode;

    @Column(name = "prerequisite_code", nullable = false, length = 20)
    private String prerequisiteCode;
}
