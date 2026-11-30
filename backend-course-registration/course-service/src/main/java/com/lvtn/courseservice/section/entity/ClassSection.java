package com.lvtn.courseservice.section.entity;

import com.lvtn.courseservice.semester.entity.Semester;
import com.lvtn.courseservice.subject.entity.Subject;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Thực thể lớp học phần (nguồn chuẩn sĩ số và version) trong course_db
@Entity
@Table(name = "class_sections")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassSection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_code", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_code", nullable = false)
    private Semester semester;

    @Column(name = "lecturer_id", nullable = false, length = 50)
    private String lecturerId;

    @Column(name = "room", length = 50)
    private String room;

    @Column(name = "max_seats", nullable = false)
    private Integer maxSeats;

    @Column(name = "version", nullable = false)
    @Builder.Default
    private Long version = 1L;

    @OneToMany(mappedBy = "classSection", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ClassSchedule> schedules = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Tăng version mỗi khi thay đổi sĩ số hoặc lịch học để đồng bộ Kafka idempotent
    public void incrementVersion() {
        this.version = (this.version == null ? 0L : this.version) + 1L;
    }

    // Thay thế toàn bộ lịch học của lớp học phần
    public void replaceSchedules(List<ClassSchedule> newSchedules) {
        this.schedules.clear();
        if (newSchedules != null) {
            for (ClassSchedule schedule : newSchedules) {
                schedule.setClassSection(this);
                this.schedules.add(schedule);
            }
        }
    }
}
