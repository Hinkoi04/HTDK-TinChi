package com.lvtn.courseservice.section.dto;

import com.lvtn.courseservice.section.entity.ClassSchedule;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// DTO khung giờ học của lớp học phần
public record ScheduleSlotDto(
        @NotNull(message = "Thứ trong tuần không được để trống.")
        @Min(value = 2, message = "Thứ trong tuần phải từ 2 đến 8.")
        @Max(value = 8, message = "Thứ trong tuần phải từ 2 đến 8.")
        Integer dayOfWeek,

        @NotNull(message = "Tiết bắt đầu không được để trống.")
        @Min(value = 1, message = "Tiết bắt đầu phải lớn hơn 0.")
        Integer startPeriod,

        @NotNull(message = "Tiết kết thúc không được để trống.")
        @Min(value = 1, message = "Tiết kết thúc phải lớn hơn 0.")
        Integer endPeriod
) {
    public static ScheduleSlotDto from(ClassSchedule schedule) {
        return new ScheduleSlotDto(
                schedule.getDayOfWeek(),
                schedule.getStartPeriod(),
                schedule.getEndPeriod()
        );
    }
}
