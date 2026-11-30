package com.lvtn.courseservice.subject.entity;

import jakarta.persistence.*;
import lombok.*;

// Thực thể quan hệ môn tiên quyết trong course_db
@Entity
@Table(name = "subject_prerequisites")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectPrerequisite {

    @EmbeddedId
    private SubjectPrerequisiteId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("subjectCode")
    @JoinColumn(name = "subject_code", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("prerequisiteCode")
    @JoinColumn(name = "prerequisite_code", nullable = false)
    private Subject prerequisite;
}
