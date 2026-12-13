package com.lvtn.enrollmentservice.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;

// Khóa chính ghép cho bảng class_schedule_snapshots
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ClassScheduleSnapshotId implements Serializable {

    @Column(name = "class_section_id", nullable = false)
    private Long classSectionId;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "start_period", nullable = false)
    private Integer startPeriod;
}
