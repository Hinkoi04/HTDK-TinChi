package com.lvtn.courseservice.semester.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDateTime;

// Thực thể học kỳ và khung thời gian mở đăng ký trong course_db
@Entity
@Table(name = "semesters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Semester {

    @Id
    @Column(name = "semester_code", nullable = false, length = 20)
    private String semesterCode;

    @Column(name = "semester_name", nullable = false, length = 100)
    private String semesterName;

    @Column(name = "registration_open_at", nullable = false)
    private LocalDateTime registrationOpenAt;

    @Column(name = "registration_close_at", nullable = false)
    private LocalDateTime registrationCloseAt;

    // Kiểm tra học kỳ có đang trong thời gian mở đăng ký hay không
    public boolean isRegistrationOpen(LocalDateTime now) {
        if (now == null || registrationOpenAt == null || registrationCloseAt == null) {
            return false;
        }
        return !now.isBefore(registrationOpenAt) && !now.isAfter(registrationCloseAt);
    }
}
