package com.lvtn.enrollmentservice.catalog.repository;

import com.lvtn.enrollmentservice.catalog.entity.ClassScheduleSnapshot;
import com.lvtn.enrollmentservice.catalog.entity.ClassScheduleSnapshotId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Truy xuất dữ liệu bảng class_schedule_snapshots
@Repository
public interface ClassScheduleSnapshotRepository extends JpaRepository<ClassScheduleSnapshot, ClassScheduleSnapshotId> {

    List<ClassScheduleSnapshot> findByIdClassSectionId(Long classSectionId);

    List<ClassScheduleSnapshot> findByIdClassSectionIdIn(List<Long> classSectionIds);

    void deleteByIdClassSectionId(Long classSectionId);
}
