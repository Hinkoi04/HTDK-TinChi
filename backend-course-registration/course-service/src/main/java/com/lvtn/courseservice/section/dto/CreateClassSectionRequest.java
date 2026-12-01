package com.lvtn.courseservice.section.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// DTO yêu cầu tạo lớp học phần mới (Admin)
public record CreateClassSectionRequest(
        @NotBlank(message = "Mã môn học không được để trống.")
        String subjectCode,

        @NotBlank(message = "Mã học kỳ không được để trống.")
        String semesterCode,

        @NotBlank(message = "Mã giảng viên không được để trống.")
        String lecturerId,

        @Size(max = 50, message = "Phòng học tối đa 50 ký tự.")
        String room,

        @NotNull(message = "Sĩ số tối đa không được để trống.")
        @Min(value = 1, message = "Sĩ số tối đa phải lớn hơn 0.")
        Integer maxSeats,

        @Valid
        List<ScheduleSlotDto> schedules,

        @NotBlank(message = "Lý do thay đổi không được để trống.")
        @Size(max = 500, message = "Lý do tối đa 500 ký tự.")
        String reason
) {}
