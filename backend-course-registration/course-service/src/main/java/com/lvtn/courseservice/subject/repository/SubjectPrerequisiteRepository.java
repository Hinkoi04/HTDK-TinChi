package com.lvtn.courseservice.subject.repository;

import com.lvtn.courseservice.subject.entity.SubjectPrerequisite;
import com.lvtn.courseservice.subject.entity.SubjectPrerequisiteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Truy xuất dữ liệu bảng subject_prerequisites
@Repository
public interface SubjectPrerequisiteRepository extends JpaRepository<SubjectPrerequisite, SubjectPrerequisiteId> {

    List<SubjectPrerequisite> findByIdSubjectCode(String subjectCode);
}
