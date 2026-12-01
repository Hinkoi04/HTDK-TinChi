package com.lvtn.courseservice.subject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

// Khóa chính ghép cho bảng subject_prerequisites
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class SubjectPrerequisiteId implements Serializable {

    @Column(name = "subject_code", nullable = false, length = 20)
    private String subjectCode;

    @Column(name = "prerequisite_code", nullable = false, length = 20)
    private String prerequisiteCode;
}
