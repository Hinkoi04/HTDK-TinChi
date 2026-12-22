package com.lvtn.courseservice.subject.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// DTO tạo hoặc cập nhật môn học (Admin)
public record UpsertSubjectRequest(
        @NotBlank(message = "Mã môn học không được để trống.")
        @Size(max = 20, message = "Mã môn học tối đa 20 ký tự.")
        String subjectCode,

        @NotBlank(message = "Tên môn học không được để trống.")
        @Size(max = 100, message = "Tên môn học tối đa 100 ký tự.")
        String subjectName,

        @NotNull(message = "Số tín chỉ không được để trống.")
        @Min(value = 1, message = "Số tín chỉ phải lớn hơn 0.")
        Integer credits
) {}
