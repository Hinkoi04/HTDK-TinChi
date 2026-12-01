package com.lvtn.courseservice.outbox.service;

import com.lvtn.courseservice.section.entity.ClassSection;

// Nghiệp vụ ghi sự kiện Outbox đồng bộ danh mục
public interface OutboxService {

    void enqueueClassSectionUpserted(ClassSection section);
}
