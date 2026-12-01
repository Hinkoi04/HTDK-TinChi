package com.lvtn.courseservice.section.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// DTO yêu cầu cập nhật sĩ số tối đa của lớp học phần (Admin)
public record UpdateMaxSeatsRequest(
        @NotNull(message = "Sĩ số tối đa không được để trống.")
        @Min(value = 1, message = "Sĩ số tối đa phải lớn hơn 0.")
        Integer maxSeats,

        @NotBlank(message = "Lý do thay đổi không được để trống.")
        @Size(max = 500, message = "Lý do tối đa 500 ký tự.")
        String reason
) {}
