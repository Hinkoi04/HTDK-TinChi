package com.lvtn.enrollmentservice.catalog.service;

import com.lvtn.common.event.ClassSectionUpsertedEvent;

// Nghiệp vụ đồng bộ bản sao lớp học phần và lịch học từ course-service
public interface CatalogSyncService {

    void syncClassSection(ClassSectionUpsertedEvent event, Integer partition, Long offset);
}
