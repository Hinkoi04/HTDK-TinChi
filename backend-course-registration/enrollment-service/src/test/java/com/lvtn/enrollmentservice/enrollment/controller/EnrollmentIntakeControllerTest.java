package com.lvtn.enrollmentservice.enrollment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.event.EnrollmentActionType;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.common.exception.GlobalExceptionHandler;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentAcceptedResponse;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentRequestDto;
import com.lvtn.enrollmentservice.enrollment.dto.EnrollmentStatusResponse;
import com.lvtn.enrollmentservice.enrollment.service.EnrollmentIntakeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class EnrollmentIntakeControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private EnrollmentIntakeService intakeService;

    @InjectMocks
    private EnrollmentIntakeController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void enroll_validRequest_returnsAccepted() throws Exception {
        EnrollmentRequestDto body = new EnrollmentRequestDto(10L, "2026_HK1", null, false, false, null);
        EnrollmentAcceptedResponse response = new EnrollmentAcceptedResponse(
                "req-uuid-1", "SV001", 10L, "2026_HK1", EnrollmentActionType.ENROLL, "PENDING", Instant.now()
        );
        when(intakeService.submitEnroll(any(), eq(2L), any(), eq("STUDENT"), eq("SV001"), eq(0)))
                .thenReturn(response);

        mockMvc.perform(post("/api/enrollments")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "STUDENT")
                        .header("X-Student-Id", "SV001")
                        .header("X-Token-Version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.requestId").value("req-uuid-1"))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void cancel_validRequest_returnsAccepted() throws Exception {
        EnrollmentAcceptedResponse response = new EnrollmentAcceptedResponse(
                "req-uuid-2", "SV001", 10L, "2026_HK1", EnrollmentActionType.CANCEL, "PENDING", Instant.now()
        );
        when(intakeService.submitCancel(eq(10L), eq("2026_HK1"), any(), any(), eq(2L), any(), eq("STUDENT"), eq("SV001"), eq(0)))
                .thenReturn(response);

        mockMvc.perform(delete("/api/enrollments/10")
                        .param("semesterCode", "2026_HK1")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "STUDENT")
                        .header("X-Student-Id", "SV001")
                        .header("X-Token-Version", "0"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.actionType").value("CANCEL"));
    }

    @Test
    void getStatus_validRequest_returnsOk() throws Exception {
        EnrollmentStatusResponse statusResponse = new EnrollmentStatusResponse(
                "req-uuid-1", "SV001", 10L, "2026_HK1", "PENDING", null, null, Instant.now()
        );
        when(intakeService.getStatus("req-uuid-1", 2L, "STUDENT", "SV001", 0))
                .thenReturn(statusResponse);

        mockMvc.perform(get("/api/enrollments/status/req-uuid-1")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "STUDENT")
                        .header("X-Student-Id", "SV001")
                        .header("X-Token-Version", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void enroll_missingGatewayHeaders_returnsUnauthorized() throws Exception {
        EnrollmentRequestDto body = new EnrollmentRequestDto(10L, "2026_HK1", null, false, false, null);

        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void enroll_duplicateRequest_returnsConflict() throws Exception {
        EnrollmentRequestDto body = new EnrollmentRequestDto(10L, "2026_HK1", null, false, false, null);
        when(intakeService.submitEnroll(any(), eq(2L), any(), eq("STUDENT"), eq("SV001"), eq(0)))
                .thenThrow(new AppException(ErrorCode.DUPLICATE_REQUEST));

        mockMvc.perform(post("/api/enrollments")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "STUDENT")
                        .header("X-Student-Id", "SV001")
                        .header("X-Token-Version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_REQUEST"));
    }
}
