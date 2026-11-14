package com.lvtn.common.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lvtn.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KafkaEventContractsTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Nested
    @DisplayName("ScheduleSlot Tests")
    class ScheduleSlotTests {

        @Test
        void createsValidScheduleSlot() {
            ScheduleSlot slot = new ScheduleSlot(2, 1, 3);
            assertThat(slot.dayOfWeek()).isEqualTo(2);
            assertThat(slot.startPeriod()).isEqualTo(1);
            assertThat(slot.endPeriod()).isEqualTo(3);
        }

        @Test
        void rejectsInvalidDayOfWeek() {
            assertThatThrownBy(() -> new ScheduleSlot(1, 1, 3))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("dayOfWeek must be between 2 and 8");

            assertThatThrownBy(() -> new ScheduleSlot(9, 1, 3))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("dayOfWeek must be between 2 and 8");
        }

        @Test
        void rejectsInvalidPeriods() {
            assertThatThrownBy(() -> new ScheduleSlot(2, 0, 3))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("startPeriod must be greater than 0");

            assertThatThrownBy(() -> new ScheduleSlot(2, 4, 3))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("startPeriod (4) cannot be greater than endPeriod (3)");
        }

        @Test
        void detectsScheduleConflictsCorrectly() {
            ScheduleSlot slot1 = new ScheduleSlot(2, 1, 3);
            ScheduleSlot slotOverlap = new ScheduleSlot(2, 3, 5);     // Giao nhau tại tiết 3
            ScheduleSlot slotInside = new ScheduleSlot(2, 2, 2);      // Nằm gọn bên trong
            ScheduleSlot slotNonOverlap = new ScheduleSlot(2, 4, 6);   // Không trùng (tiết 4-6)
            ScheduleSlot slotDifferentDay = new ScheduleSlot(3, 1, 3); // Cùng tiết nhưng khác thứ

            assertThat(slot1.conflictsWith(slotOverlap)).isTrue();
            assertThat(slot1.conflictsWith(slotInside)).isTrue();
            assertThat(slot1.conflictsWith(slotNonOverlap)).isFalse();
            assertThat(slot1.conflictsWith(slotDifferentDay)).isFalse();
            assertThat(slot1.conflictsWith(null)).isFalse();
        }

        @Test
        void serializesAndDeserializesScheduleSlot() throws Exception {
            ScheduleSlot slot = new ScheduleSlot(3, 1, 4);
            String json = objectMapper.writeValueAsString(slot);
            ScheduleSlot deserialized = objectMapper.readValue(json, ScheduleSlot.class);
            assertThat(deserialized).isEqualTo(slot);
        }
    }

    @Nested
    @DisplayName("ClassSectionUpsertedEvent Tests")
    class ClassSectionUpsertedEventTests {

        @Test
        void createsValidEventWithFullState() {
            List<ScheduleSlot> schedules = List.of(
                    new ScheduleSlot(2, 1, 3),
                    new ScheduleSlot(4, 7, 9)
            );

            ClassSectionUpsertedEvent event = new ClassSectionUpsertedEvent(
                    101L, "IT001", "Nhập môn Lập trình", "2026_HK1",
                    60, 1L, schedules
            );

            assertThat(event.sectionId()).isEqualTo(101L);
            assertThat(event.subjectCode()).isEqualTo("IT001");
            assertThat(event.subjectName()).isEqualTo("Nhập môn Lập trình");
            assertThat(event.semesterCode()).isEqualTo("2026_HK1");
            assertThat(event.maxSeats()).isEqualTo(60);
            assertThat(event.version()).isEqualTo(1L);
            assertThat(event.schedules()).hasSize(2);
            assertThat(event.timestamp()).isNotNull();
        }

        @Test
        void ensuresImmutabilityOfSchedules() {
            List<ScheduleSlot> mutableList = new ArrayList<>();
            mutableList.add(new ScheduleSlot(2, 1, 3));

            ClassSectionUpsertedEvent event = new ClassSectionUpsertedEvent(
                    101L, "IT001", "Nhập môn Lập trình", "2026_HK1",
                    60, 1L, mutableList
            );

            mutableList.add(new ScheduleSlot(3, 1, 3));
            assertThat(event.schedules()).hasSize(1);

            assertThatThrownBy(() -> event.schedules().add(new ScheduleSlot(5, 1, 3)))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void rejectsInvalidParameters() {
            assertThatThrownBy(() -> new ClassSectionUpsertedEvent(
                    null, "IT001", "Name", "2026_HK1", 60, 1L, List.of()))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("sectionId must not be null");

            assertThatThrownBy(() -> new ClassSectionUpsertedEvent(
                    1L, "", "Name", "2026_HK1", 60, 1L, List.of()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("subjectCode must not be blank");

            assertThatThrownBy(() -> new ClassSectionUpsertedEvent(
                    1L, "IT001", "Name", "2026_HK1", 0, 1L, List.of()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("maxSeats must be greater than 0");

            assertThatThrownBy(() -> new ClassSectionUpsertedEvent(
                    1L, "IT001", "Name", "2026_HK1", 60, 0L, List.of()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("version must be at least 1");
        }

        @Test
        void serializesAndDeserializesClassSectionUpsertedEvent() throws Exception {
            ClassSectionUpsertedEvent event = new ClassSectionUpsertedEvent(
                    50L, "CS201", "Cấu trúc dữ liệu", "2026_HK1",
                    80, 2L, List.of(new ScheduleSlot(2, 1, 3)), Instant.now()
            );

            String json = objectMapper.writeValueAsString(event);
            ClassSectionUpsertedEvent deserialized = objectMapper.readValue(json, ClassSectionUpsertedEvent.class);

            assertThat(deserialized.sectionId()).isEqualTo(event.sectionId());
            assertThat(deserialized.subjectCode()).isEqualTo(event.subjectCode());
            assertThat(deserialized.subjectName()).isEqualTo(event.subjectName());
            assertThat(deserialized.semesterCode()).isEqualTo(event.semesterCode());
            assertThat(deserialized.maxSeats()).isEqualTo(event.maxSeats());
            assertThat(deserialized.version()).isEqualTo(event.version());
            assertThat(deserialized.schedules()).isEqualTo(event.schedules());
        }
    }

    @Nested
    @DisplayName("EnrollmentCommandEvent Tests")
    class EnrollmentCommandEventTests {

        @Test
        void createsStudentEnrollCommandSuccessfully() {
            String requestId = UUID.randomUUID().toString();
            EnrollmentCommandEvent command = EnrollmentCommandEvent.forStudentEnroll(
                    requestId, "SV001", 100L, "2026_HK1", 10L
            );

            assertThat(command.requestId()).isEqualTo(requestId);
            assertThat(command.studentId()).isEqualTo("SV001");
            assertThat(command.classSectionId()).isEqualTo(100L);
            assertThat(command.semesterCode()).isEqualTo("2026_HK1");
            assertThat(command.actionType()).isEqualTo(EnrollmentActionType.ENROLL);
            assertThat(command.requestSource()).isEqualTo(RequestSource.STUDENT);
            assertThat(command.requestedByUserId()).isEqualTo(10L);
            assertThat(command.overridePrereq()).isFalse();
            assertThat(command.overrideSchedule()).isFalse();
            assertThat(command.reason()).isNull();
            assertThat(command.timestamp()).isNotNull();
        }

        @Test
        void createsStudentCancelCommandSuccessfully() {
            String requestId = UUID.randomUUID().toString();
            EnrollmentCommandEvent command = EnrollmentCommandEvent.forStudentCancel(
                    requestId, "SV001", 100L, "2026_HK1", 10L, "Trùng lịch đột xuất"
            );

            assertThat(command.actionType()).isEqualTo(EnrollmentActionType.CANCEL);
            assertThat(command.reason()).isEqualTo("Trùng lịch đột xuất");
        }

        @Test
        void studentCannotOverrideConstraints() {
            String requestId = UUID.randomUUID().toString();

            assertThatThrownBy(() -> new EnrollmentCommandEvent(
                    requestId, "SV001", 100L, "2026_HK1",
                    EnrollmentActionType.ENROLL, RequestSource.STUDENT,
                    10L, true, false, null, Instant.now()
            )).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Students cannot override");

            assertThatThrownBy(() -> new EnrollmentCommandEvent(
                    requestId, "SV001", 100L, "2026_HK1",
                    EnrollmentActionType.ENROLL, RequestSource.STUDENT,
                    10L, false, true, null, Instant.now()
            )).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Students cannot override");
        }

        @Test
        void adminRequestsMustIncludeUserIdAndReason() {
            String requestId = UUID.randomUUID().toString();

            // Missing requestedByUserId
            assertThatThrownBy(() -> new EnrollmentCommandEvent(
                    requestId, "SV001", 100L, "2026_HK1",
                    EnrollmentActionType.ENROLL, RequestSource.ADMIN,
                    null, true, true, "Đặc cách", Instant.now()
            )).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Admin requests must include requestedByUserId");

            // Blank reason
            assertThatThrownBy(() -> new EnrollmentCommandEvent(
                    requestId, "SV001", 100L, "2026_HK1",
                    EnrollmentActionType.ENROLL, RequestSource.ADMIN,
                    1L, true, true, "   ", Instant.now()
            )).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Admin requests must include a non-blank reason");
        }

        @Test
        void createsAdminOverrideEnrollCommand() {
            String requestId = UUID.randomUUID().toString();
            EnrollmentCommandEvent command = EnrollmentCommandEvent.forAdminEnroll(
                    requestId, "SV001", 100L, "2026_HK1", 1L, true, true, "Quyết định phê duyệt đặc cách từ khoa"
            );

            assertThat(command.requestSource()).isEqualTo(RequestSource.ADMIN);
            assertThat(command.overridePrereq()).isTrue();
            assertThat(command.overrideSchedule()).isTrue();
            assertThat(command.requestedByUserId()).isEqualTo(1L);
            assertThat(command.reason()).isEqualTo("Quyết định phê duyệt đặc cách từ khoa");
        }

        @Test
        void serializesAndDeserializesEnrollmentCommandEvent() throws Exception {
            String requestId = UUID.randomUUID().toString();
            EnrollmentCommandEvent command = EnrollmentCommandEvent.forStudentEnroll(
                    requestId, "SV002", 150L, "2026_HK1", 20L
            );

            String json = objectMapper.writeValueAsString(command);
            EnrollmentCommandEvent deserialized = objectMapper.readValue(json, EnrollmentCommandEvent.class);

            assertThat(deserialized.requestId()).isEqualTo(command.requestId());
            assertThat(deserialized.studentId()).isEqualTo(command.studentId());
            assertThat(deserialized.classSectionId()).isEqualTo(command.classSectionId());
            assertThat(deserialized.actionType()).isEqualTo(command.actionType());
            assertThat(deserialized.requestSource()).isEqualTo(command.requestSource());
        }
    }

    @Nested
    @DisplayName("EnrollmentResultEvent Tests")
    class EnrollmentResultEventTests {

        @Test
        void createsSuccessResultEvent() {
            String eventId = UUID.randomUUID().toString();
            String requestId = UUID.randomUUID().toString();

            EnrollmentResultEvent result = EnrollmentResultEvent.success(
                    eventId, requestId, "SV001", 200L,
                    EnrollmentActionType.ENROLL, "2026_HK1"
            );

            assertThat(result.eventId()).isEqualTo(eventId);
            assertThat(result.requestId()).isEqualTo(requestId);
            assertThat(result.studentId()).isEqualTo("SV001");
            assertThat(result.classSectionId()).isEqualTo(200L);
            assertThat(result.status()).isEqualTo(EnrollmentStatus.SUCCESS);
            assertThat(result.failureCode()).isNull();
            assertThat(result.failureReason()).isNull();
            assertThat(result.actionType()).isEqualTo(EnrollmentActionType.ENROLL);
            assertThat(result.semesterCode()).isEqualTo("2026_HK1");
            assertThat(result.timestamp()).isNotNull();
        }

        @Test
        void createsFailureResultEventWithErrorCode() {
            String eventId = UUID.randomUUID().toString();
            String requestId = UUID.randomUUID().toString();

            EnrollmentResultEvent result = EnrollmentResultEvent.failure(
                    eventId, requestId, "SV001", 200L,
                    EnrollmentActionType.ENROLL, "2026_HK1",
                    ErrorCode.CLASS_FULL
            );

            assertThat(result.status()).isEqualTo(EnrollmentStatus.FAILED);
            assertThat(result.failureCode()).isEqualTo("CLASS_FULL");
            assertThat(result.failureReason()).isEqualTo(ErrorCode.CLASS_FULL.getMessage());
        }

        @Test
        void createsFailureResultEventWithCustomReason() {
            String eventId = UUID.randomUUID().toString();
            String requestId = UUID.randomUUID().toString();

            EnrollmentResultEvent result = EnrollmentResultEvent.failure(
                    eventId, requestId, "SV001", 200L,
                    EnrollmentActionType.ENROLL, "2026_HK1",
                    ErrorCode.PREREQ_MISSING, "Chưa đạt môn CS101"
            );

            assertThat(result.status()).isEqualTo(EnrollmentStatus.FAILED);
            assertThat(result.failureCode()).isEqualTo("PREREQ_MISSING");
            assertThat(result.failureReason()).isEqualTo("Chưa đạt môn CS101");
        }

        @Test
        void rejectsFailedStatusWithoutFailureCode() {
            String eventId = UUID.randomUUID().toString();
            String requestId = UUID.randomUUID().toString();

            assertThatThrownBy(() -> new EnrollmentResultEvent(
                    eventId, requestId, "SV001", 200L,
                    EnrollmentStatus.FAILED, null, "Lỗi gì đó"
            )).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("failureCode must not be blank when status is FAILED");
        }

        @Test
        void serializesAndDeserializesEnrollmentResultEvent() throws Exception {
            String eventId = UUID.randomUUID().toString();
            String requestId = UUID.randomUUID().toString();

            EnrollmentResultEvent result = EnrollmentResultEvent.success(
                    eventId, requestId, "SV003", 300L,
                    EnrollmentActionType.CANCEL, "2026_HK1"
            );

            String json = objectMapper.writeValueAsString(result);
            EnrollmentResultEvent deserialized = objectMapper.readValue(json, EnrollmentResultEvent.class);

            assertThat(deserialized.eventId()).isEqualTo(result.eventId());
            assertThat(deserialized.requestId()).isEqualTo(result.requestId());
            assertThat(deserialized.status()).isEqualTo(result.status());
            assertThat(deserialized.actionType()).isEqualTo(result.actionType());
        }
    }

    @Nested
    @DisplayName("KafkaTopics and ShardUtils Tests")
    class KafkaTopicsAndShardUtilsTests {

        @Test
        void validatesKafkaTopicConstants() {
            assertThat(KafkaTopics.COURSE_SECTION_EVENTS).isEqualTo("course.section.events");
            assertThat(KafkaTopics.ENROLLMENT_COMMANDS).isEqualTo("enrollment.commands");
            assertThat(KafkaTopics.ENROLLMENT_RESULTS).isEqualTo("enrollment.results");
        }

        @Test
        void calculatesShardIdWithinValidRange() {
            for (int i = 0; i < 100; i++) {
                String requestId = UUID.randomUUID().toString();
                int shardId = OutboxShardUtils.calculateShardId(requestId);
                assertThat(shardId).isBetween(0, 15);
            }
        }

        @Test
        void calculatesDeterministicShardId() {
            String fixedRequestId = "123e4567-e89b-12d3-a456-426614174000";
            int shard1 = OutboxShardUtils.calculateShardId(fixedRequestId);
            int shard2 = OutboxShardUtils.calculateShardId(fixedRequestId);
            assertThat(shard1).isEqualTo(shard2);
        }
    }
}
