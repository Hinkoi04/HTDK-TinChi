package com.lvtn.enrollmentservice.catalog.repository;

import com.lvtn.enrollmentservice.catalog.entity.SubjectPrerequisiteSnapshot;
import com.lvtn.enrollmentservice.catalog.entity.SubjectPrerequisiteSnapshotId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Truy xuất dữ liệu bảng subject_prerequisite_snapshots
@Repository
public interface SubjectPrerequisiteSnapshotRepository extends JpaRepository<SubjectPrerequisiteSnapshot, SubjectPrerequisiteSnapshotId> {

    List<SubjectPrerequisiteSnapshot> findByIdSubjectCode(String subjectCode);
}
