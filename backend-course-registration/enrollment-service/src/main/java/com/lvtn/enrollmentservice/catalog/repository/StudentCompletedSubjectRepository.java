package com.lvtn.enrollmentservice.catalog.repository;

import com.lvtn.enrollmentservice.catalog.entity.StudentCompletedSubject;
import com.lvtn.enrollmentservice.catalog.entity.StudentCompletedSubjectId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Truy xuất dữ liệu bảng student_completed_subjects
@Repository
public interface StudentCompletedSubjectRepository extends JpaRepository<StudentCompletedSubject, StudentCompletedSubjectId> {

    List<StudentCompletedSubject> findByIdStudentIdAndPassedTrue(String studentId);
}
