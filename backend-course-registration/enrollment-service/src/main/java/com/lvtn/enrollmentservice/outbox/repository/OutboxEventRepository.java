package com.lvtn.enrollmentservice.outbox.repository;

import com.lvtn.enrollmentservice.outbox.entity.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Truy xuất dữ liệu bảng outbox_events theo từng shard
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByShardIdAndPublishedAtIsNullOrderByCreatedAtAsc(Integer shardId, Pageable pageable);
}
