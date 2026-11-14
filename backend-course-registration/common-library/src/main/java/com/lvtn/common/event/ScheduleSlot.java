package com.lvtn.common.event;

import java.util.Objects;

/**
 * Đại diện cho một khung giờ học trong tuần của lớp học phần.
 * Ánh xạ với ràng buộc trong database (chk_day: 2..8, chk_period: start > 0, start <= end).
 *
 * @param dayOfWeek   Thứ trong tuần (2: Thứ Hai, ..., 8: Chủ Nhật)
 * @param startPeriod Tiết bắt đầu (startPeriod > 0)
 * @param endPeriod   Tiết kết thúc (endPeriod >= startPeriod)
 */
public record ScheduleSlot(
        Integer dayOfWeek,
        Integer startPeriod,
        Integer endPeriod
) {
    public ScheduleSlot {
        Objects.requireNonNull(dayOfWeek, "dayOfWeek must not be null");
        Objects.requireNonNull(startPeriod, "startPeriod must not be null");
        Objects.requireNonNull(endPeriod, "endPeriod must not be null");

        if (dayOfWeek < 2 || dayOfWeek > 8) {
            throw new IllegalArgumentException("dayOfWeek must be between 2 and 8 (2=Monday, 8=Sunday)");
        }
        if (startPeriod <= 0) {
            throw new IllegalArgumentException("startPeriod must be greater than 0");
        }
        if (startPeriod > endPeriod) {
            throw new IllegalArgumentException("startPeriod (" + startPeriod + ") cannot be greater than endPeriod (" + endPeriod + ")");
        }
    }

    /**
     * Kiểm tra xem khung giờ này có bị trùng lặp (xung đột) với khung giờ khác hay không.
     * Trùng lặp xảy ra khi cùng thứ trong tuần và các tiết học giao nhau.
     *
     * @param other Khung giờ khác để so sánh
     * @return true nếu xung đột, ngược lại false
     */
    public boolean conflictsWith(ScheduleSlot other) {
        if (other == null || !Objects.equals(this.dayOfWeek, other.dayOfWeek)) {
            return false;
        }
        return this.startPeriod <= other.endPeriod && other.startPeriod <= this.endPeriod;
    }
}
