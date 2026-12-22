package com.lvtn.enrollmentservice.enrollment.controller;

import com.lvtn.common.exception.GlobalExceptionHandler;
import com.lvtn.enrollmentservice.audit.repository.AdminAuditLogRepository;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessage;
import com.lvtn.enrollmentservice.dlq.entity.FailedMessageStatus;
import com.lvtn.enrollmentservice.dlq.repository.FailedMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class EnrollmentAdminControllerTest {

    private MockMvc mockMvc;

    @Mock
    private FailedMessageRepository failedMessageRepository;
    @Mock
    private AdminAuditLogRepository adminAuditLogRepository;

    @InjectMocks
    private EnrollmentAdminController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listDlq_admin_returnsOk() throws Exception {
        FailedMessage msg = FailedMessage.builder()
                .id(1L)
                .requestId("req-1")
                .topic("enrollment.commands")
                .errorMessage("Timeout")
                .attemptCount(3)
                .status(FailedMessageStatus.OPEN)
                .build();
        when(failedMessageRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(msg)));

        mockMvc.perform(get("/api/enrollments/admin/dlq")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data[0].requestId").value("req-1"));
    }

    @Test
    void resolveDlq_admin_marksResolved() throws Exception {
        FailedMessage msg = FailedMessage.builder()
                .id(1L)
                .requestId("req-1")
                .status(FailedMessageStatus.OPEN)
                .build();
        when(failedMessageRepository.findById(1L)).thenReturn(Optional.of(msg));
        when(failedMessageRepository.save(any(FailedMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/enrollments/admin/dlq/1/resolve")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));
    }

    @Test
    void listAuditLogs_nonAdmin_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/enrollments/admin/audit-logs")
                        .header("X-User-Role", "STUDENT"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
