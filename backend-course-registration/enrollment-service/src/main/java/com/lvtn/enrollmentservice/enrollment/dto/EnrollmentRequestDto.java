package com.lvtn.enrollmentservice.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// DTO yêu cầu đăng ký lớp học phần (Intake API)
public record EnrollmentRequestDto(
        @NotNull(message = "Mã lớp học phần không được để trống.")
        Long classSectionId,

        @NotBlank(message = "Mã học kỳ không được để trống.")
        String semesterCode,

        // Chỉ dùng khi ADMIN đăng ký thay sinh viên
        String studentId,
        Boolean overridePrereq,
        Boolean overrideSchedule,

        @Size(max = 500, message = "Lý do tối đa 500 ký tự.")
        String reason
) {}
