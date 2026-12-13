package com.lvtn.enrollmentservice.enrollment.entity;

import com.lvtn.common.event.RequestSource;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

// Thực thể lưu kết quả xử lý yêu cầu đăng ký/hủy môn trong enrollment_db
@Entity
@Table(name = "enrollment_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, unique = true, length = 36)
    private String requestId;

    @Column(name = "student_id", nullable = false, length = 50)
    private String studentId;

    @Column(name = "class_section_id", nullable = false)
    private Long classSectionId;

    @Column(name = "semester_code", nullable = false, length = 20)
    private String semesterCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EnrollmentRequestStatus status;

    @Column(name = "failure_code", length = 50)
    private String failureCode;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_source", nullable = false, length = 20)
    @Builder.Default
    private RequestSource requestSource = RequestSource.STUDENT;

    @Column(name = "requested_by_user_id")
    private Long requestedByUserId;

    @Column(name = "override_prereq", nullable = false)
    @Builder.Default
    private Boolean overridePrereq = false;

    @Column(name = "override_schedule", nullable = false)
    @Builder.Default
    private Boolean overrideSchedule = false;

    @Column(name = "kafka_partition")
    private Integer kafkaPartition;

    @Column(name = "kafka_offset")
    private Long kafkaOffset;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "attempt_count", nullable = false)
    @Builder.Default
    private Integer attemptCount = 1;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;
}
