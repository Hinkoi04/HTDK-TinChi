package com.lvtn.courseservice.audit.repository;

import com.lvtn.courseservice.audit.entity.AdminAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Truy xuất dữ liệu bảng admin_audit_logs (chỉ dùng SELECT/INSERT, tuyệt đối không UPDATE/DELETE)
@Repository
public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

    List<AdminAuditLog> findByCorrelationIdOrderByCreatedAtAsc(String correlationId);

    List<AdminAuditLog> findByTargetTypeAndTargetIdOrderByCreatedAtDesc(String targetType, String targetId);
}
