package com.lvtn.enrollmentservice.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Thực thể bản sao lịch học lớp học phần trong enrollment_db
@Entity
@Table(name = "class_schedule_snapshots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassScheduleSnapshot {

    @EmbeddedId
    private ClassScheduleSnapshotId id;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "end_period", nullable = false)
    private Integer endPeriod;
}
