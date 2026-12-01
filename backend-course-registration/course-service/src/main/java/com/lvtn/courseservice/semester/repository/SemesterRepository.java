package com.lvtn.courseservice.semester.repository;

import com.lvtn.courseservice.semester.entity.Semester;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

// Truy xuất dữ liệu bảng semesters
@Repository
public interface SemesterRepository extends JpaRepository<Semester, String> {

    @Query("SELECT s FROM Semester s WHERE s.registrationOpenAt <= :now AND s.registrationCloseAt >= :now ORDER BY s.registrationOpenAt DESC")
    List<Semester> findOpenForRegistration(@Param("now") LocalDateTime now);
}
