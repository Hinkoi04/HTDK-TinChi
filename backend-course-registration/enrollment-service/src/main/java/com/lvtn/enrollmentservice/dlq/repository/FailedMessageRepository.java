package com.lvtn.enrollmentservice.dlq.repository;

import com.lvtn.enrollmentservice.dlq.entity.FailedMessage;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessageStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Truy xuất dữ liệu bảng failed_messages (DLQ)
@Repository
public interface FailedMessageRepository extends JpaRepository<FailedMessage, Long> {

    boolean existsByRequestId(String requestId);

    Optional<FailedMessage> findByRequestId(String requestId);

    List<FailedMessage> findByStatusOrderByIdAsc(FailedMessageStatus status, Pageable pageable);
}
