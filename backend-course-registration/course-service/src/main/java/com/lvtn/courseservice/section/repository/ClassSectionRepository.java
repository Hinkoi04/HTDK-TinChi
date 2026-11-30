package com.lvtn.courseservice.section.repository;

import com.lvtn.courseservice.section.entity.ClassSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Truy xuất dữ liệu bảng class_sections
@Repository
public interface ClassSectionRepository extends JpaRepository<ClassSection, Long> {

    @Query("""
            SELECT DISTINCT cs FROM ClassSection cs
            JOIN FETCH cs.subject
            JOIN FETCH cs.semester
            LEFT JOIN FETCH cs.schedules
            WHERE cs.semester.semesterCode = :semesterCode
            ORDER BY cs.subject.subjectCode ASC, cs.id ASC
            """)
    List<ClassSection> findBySemesterCodeWithDetails(@Param("semesterCode") String semesterCode);

    @Query("""
            SELECT DISTINCT cs FROM ClassSection cs
            JOIN FETCH cs.subject
            JOIN FETCH cs.semester
            LEFT JOIN FETCH cs.schedules
            WHERE cs.semester.semesterCode = :semesterCode
              AND cs.subject.subjectCode = :subjectCode
            ORDER BY cs.id ASC
            """)
    List<ClassSection> findBySemesterAndSubjectWithDetails(
            @Param("semesterCode") String semesterCode,
            @Param("subjectCode") String subjectCode
    );

    @Query("""
            SELECT cs FROM ClassSection cs
            JOIN FETCH cs.subject
            JOIN FETCH cs.semester
            LEFT JOIN FETCH cs.schedules
            WHERE cs.id = :id
            """)
    Optional<ClassSection> findByIdWithDetails(@Param("id") Long id);
}
