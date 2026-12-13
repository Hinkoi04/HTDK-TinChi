package com.lvtn.enrollmentservice.catalog.repository;

import com.lvtn.enrollmentservice.catalog.entity.ClassSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

// Truy xuất dữ liệu bảng class_seats
@Repository
public interface ClassSeatRepository extends JpaRepository<ClassSeat, Long> {

    @Modifying
    @Query("UPDATE ClassSeat c SET c.availableSeats = c.availableSeats - 1 WHERE c.classSectionId = :sectionId AND c.availableSeats > 0")
    int decrementAvailableSeats(@Param("sectionId") Long sectionId);

    @Modifying
    @Query("UPDATE ClassSeat c SET c.availableSeats = c.availableSeats + 1 WHERE c.classSectionId = :sectionId AND c.availableSeats < c.maxSeats")
    int incrementAvailableSeats(@Param("sectionId") Long sectionId);
}
