package com.lvtn.enrollmentservice.enrollment.repository;

import com.lvtn.enrollmentservice.enrollment.entity.StudentSemesterLock;
import com.lvtn.enrollmentservice.enrollment.entity.StudentSemesterLockId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Truy xuất dữ liệu bảng student_semester_locks (hỗ trợ khóa bi quan FOR UPDATE)
@Repository
public interface StudentSemesterLockRepository extends JpaRepository<StudentSemesterLock, StudentSemesterLockId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM StudentSemesterLock l WHERE l.id = :id")
    Optional<StudentSemesterLock> findByIdForUpdate(@Param("id") StudentSemesterLockId id);
}
