package com.lvtn.courseservice.subject.repository;

import com.lvtn.courseservice.subject.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Truy xuất dữ liệu bảng subjects
@Repository
public interface SubjectRepository extends JpaRepository<Subject, String> {
}
