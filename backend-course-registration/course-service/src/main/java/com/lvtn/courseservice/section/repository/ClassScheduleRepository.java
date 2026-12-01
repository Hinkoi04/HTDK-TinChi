package com.lvtn.courseservice.section.repository;

import com.lvtn.courseservice.section.entity.ClassSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Truy xuất dữ liệu bảng class_schedules
@Repository
public interface ClassScheduleRepository extends JpaRepository<ClassSchedule, Long> {

    List<ClassSchedule> findByClassSectionIdOrderByDayOfWeekAscStartPeriodAsc(Long classSectionId);
}
