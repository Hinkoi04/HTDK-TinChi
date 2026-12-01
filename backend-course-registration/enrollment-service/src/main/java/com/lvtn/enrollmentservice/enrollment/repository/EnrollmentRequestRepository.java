package com.lvtn.enrollmentservice.enrollment.repository;

import com.lvtn.enrollmentservice.enrollment.entity.EnrollmentRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Truy xuất dữ liệu bảng enrollment_requests
@Repository
public interface EnrollmentRequestRepository extends JpaRepository<EnrollmentRequest, Long> {

    boolean existsByRequestId(String requestId);

    Optional<EnrollmentRequest> findByRequestId(String requestId);
}
