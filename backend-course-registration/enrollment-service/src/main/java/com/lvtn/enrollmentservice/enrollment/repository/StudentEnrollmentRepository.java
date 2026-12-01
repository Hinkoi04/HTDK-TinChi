package com.lvtn.enrollmentservice.enrollment.repository;

import com.lvtn.enrollmentservice.enrollment.entity.StudentEnrollment;
import com.lvtn.enrollmentservice.enrollment.entity.StudentEnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Truy xuất dữ liệu bảng student_enrollments
@Repository
public interface StudentEnrollmentRepository extends JpaRepository<StudentEnrollment, Long> {

    long countByClassSectionIdAndStatus(Long classSectionId, StudentEnrollmentStatus status);

    boolean existsByStudentIdAndSemesterCodeAndSubjectCodeAndStatus(
            String studentId,
            String semesterCode,
            String subjectCode,
            StudentEnrollmentStatus status
    );

    Optional<StudentEnrollment> findByStudentIdAndClassSectionIdAndStatus(
            String studentId,
            Long classSectionId,
            StudentEnrollmentStatus status
    );

    List<StudentEnrollment> findByStudentIdAndSemesterCodeAndStatus(
            String studentId,
            String semesterCode,
            StudentEnrollmentStatus status
    );
}
