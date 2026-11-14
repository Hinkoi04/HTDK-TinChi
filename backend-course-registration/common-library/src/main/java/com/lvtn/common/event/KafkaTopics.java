package com.lvtn.common.event;

/**
 * Định nghĩa tên các topic Kafka dùng chung giữa các microservices.
 */
public final class KafkaTopics {

    /**
     * Topic đồng bộ thông tin lớp học phần (Full State) từ course-service sang enrollment-service.
     * Message Key: String biểu diễn sectionId (đảm bảo thứ tự theo từng lớp học phần).
     */
    public static final String COURSE_SECTION_EVENTS = "course.section.events";

    /**
     * Topic gửi lệnh đăng ký / hủy môn từ Intake API sang Seat Allocation Consumer.
     * Message Key: String biểu diễn classSectionId (đảm bảo tuần tự hóa các request vào cùng 1 lớp học phần).
     */
    public static final String ENROLLMENT_COMMANDS = "enrollment.commands";

    /**
     * Topic gửi kết quả xử lý đăng ký môn từ Outbox Poller sang Notification / WebSocket service.
     * Message Key: String biểu diễn studentId hoặc requestId.
     */
    public static final String ENROLLMENT_RESULTS = "enrollment.results";

    private KafkaTopics() {
        // Utility class, không thể khởi tạo
    }
}
