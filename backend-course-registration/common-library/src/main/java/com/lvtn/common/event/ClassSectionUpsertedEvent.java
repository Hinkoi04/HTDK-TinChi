package com.lvtn.common.event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Event mang trạng thái đầy đủ (Full State) của lớp học phần từ course-service sang enrollment-service.
 * Được lưu trong outbox_events của course_db và publish lên Kafka topic 'course.section.events'.
 *
 * @param sectionId    ID của lớp học phần (nguồn chuẩn: course_db.class_sections.id)
 * @param subjectCode  Mã môn học (VD: CS101)
 * @param subjectName  Tên môn học (VD: Nhập môn lập trình)
 * @param semesterCode Mã học kỳ (VD: 2026_HK1)
 * @param maxSeats     Sĩ số tối đa (nguồn chuẩn quản lý bởi course-service)
 * @param version      Phiên bản lớp học phần (tăng mỗi khi sửa sĩ số hoặc lịch)
 * @param schedules    Danh sách các khung giờ học (Full State snapshot)
 * @param timestamp    Thời điểm phát sinh sự kiện
 */
public record ClassSectionUpsertedEvent(
        Long sectionId,
        String subjectCode,
        String subjectName,
        String semesterCode,
        Integer maxSeats,
        Long version,
        List<ScheduleSlot> schedules,
        Instant timestamp
) {
    public ClassSectionUpsertedEvent {
        Objects.requireNonNull(sectionId, "sectionId must not be null");
        Objects.requireNonNull(subjectCode, "subjectCode must not be null");
        Objects.requireNonNull(subjectName, "subjectName must not be null");
        Objects.requireNonNull(semesterCode, "semesterCode must not be null");
        Objects.requireNonNull(maxSeats, "maxSeats must not be null");
        Objects.requireNonNull(version, "version must not be null");

        if (subjectCode.isBlank()) {
            throw new IllegalArgumentException("subjectCode must not be blank");
        }
        if (subjectName.isBlank()) {
            throw new IllegalArgumentException("subjectName must not be blank");
        }
        if (semesterCode.isBlank()) {
            throw new IllegalArgumentException("semesterCode must not be blank");
        }
        if (maxSeats <= 0) {
            throw new IllegalArgumentException("maxSeats must be greater than 0");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be at least 1");
        }

        schedules = schedules == null ? List.of() : List.copyOf(schedules);
        timestamp = timestamp == null ? Instant.now() : timestamp;
    }

    public ClassSectionUpsertedEvent(
            Long sectionId,
            String subjectCode,
            String subjectName,
            String semesterCode,
            Integer maxSeats,
            Long version,
            List<ScheduleSlot> schedules
    ) {
        this(sectionId, subjectCode, subjectName, semesterCode, maxSeats, version, schedules, Instant.now());
    }
}
