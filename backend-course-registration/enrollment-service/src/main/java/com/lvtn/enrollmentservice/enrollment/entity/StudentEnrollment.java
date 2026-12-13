package com.lvtn.enrollmentservice.enrollment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

// Thực thể lưu kết quả đăng ký học phần của sinh viên trong enrollment_db
@Entity
@Table(name = "student_enrollments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false, length = 50)
    private String studentId;

    @Column(name = "class_section_id", nullable = false)
    private Long classSectionId;

    @Column(name = "semester_code", nullable = false, length = 20)
    private String semesterCode;

    @Column(name = "subject_code", nullable = false, length = 20)
    private String subjectCode;

    @Column(name = "subject_name", nullable = false, length = 100)
    private String subjectName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private StudentEnrollmentStatus status = StudentEnrollmentStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private Instant enrolledAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancelled_by_user_id")
    private Long cancelledByUserId;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    @Column(name = "request_id", nullable = false, unique = true, length = 36)
    private String requestId;

    // Cột virtual generated trong TiDB (1 khi ACTIVE, NULL khi CANCELLED) -> chỉ đọc
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "active_key", insertable = false, updatable = false)
    private Integer activeKey;
}
