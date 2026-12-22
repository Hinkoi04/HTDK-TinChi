package com.lvtn.courseservice.semester.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

// DTO tạo hoặc cập nhật học kỳ (Admin)
public record UpsertSemesterRequest(
        @NotBlank(message = "Mã học kỳ không được để trống.")
        @Size(max = 20, message = "Mã học kỳ tối đa 20 ký tự.")
        String semesterCode,

        @NotBlank(message = "Tên học kỳ không được để trống.")
        @Size(max = 100, message = "Tên học kỳ tối đa 100 ký tự.")
        String semesterName,

        @NotNull(message = "Thời gian mở đăng ký không được để trống.")
        LocalDateTime registrationOpenAt,

        @NotNull(message = "Thời gian đóng đăng ký không được để trống.")
        LocalDateTime registrationCloseAt
) {}
