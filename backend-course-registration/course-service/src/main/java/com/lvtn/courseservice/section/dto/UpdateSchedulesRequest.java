package com.lvtn.courseservice.section.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// DTO yêu cầu cập nhật lịch học của lớp học phần (Admin)
public record UpdateSchedulesRequest(
        @NotNull(message = "Danh sách lịch học không được để trống.")
        @Valid
        List<ScheduleSlotDto> schedules,

        @NotBlank(message = "Lý do thay đổi không được để trống.")
        @Size(max = 500, message = "Lý do tối đa 500 ký tự.")
        String reason
) {}
