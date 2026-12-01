package com.lvtn.courseservice.section.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Thực thể lịch học của lớp học phần trong course_db
@Entity
@Table(name = "class_schedules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_section_id", nullable = false)
    private ClassSection classSection;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "start_period", nullable = false)
    private Integer startPeriod;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "end_period", nullable = false)
    private Integer endPeriod;
}
