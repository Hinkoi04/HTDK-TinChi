package com.lvtn.courseservice.section.service;

import com.lvtn.courseservice.section.dto.*;

// Nghiệp vụ Admin quản lý lớp học phần, ghi Audit và Outbox trong cùng 1 transaction
public interface ClassSectionAdminService {

    ClassSectionResponse createSection(
            CreateClassSectionRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    );

    ClassSectionResponse updateSection(
            Long sectionId,
            UpdateClassSectionRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    );

    ClassSectionResponse updateMaxSeats(
            Long sectionId,
            UpdateMaxSeatsRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    );

    ClassSectionResponse updateSchedules(
            Long sectionId,
            UpdateSchedulesRequest request,
            Long adminUserId,
            String adminUsername,
            String correlationId
    );
}
