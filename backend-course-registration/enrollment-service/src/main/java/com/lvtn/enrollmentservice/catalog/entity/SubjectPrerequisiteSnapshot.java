package com.lvtn.enrollmentservice.catalog.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

// Thực thể bản sao quan hệ tiên quyết trong enrollment_db
@Entity
@Table(name = "subject_prerequisite_snapshots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectPrerequisiteSnapshot {

    @EmbeddedId
    private SubjectPrerequisiteSnapshotId id;
}
