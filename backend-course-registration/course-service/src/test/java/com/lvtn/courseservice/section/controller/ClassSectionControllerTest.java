package com.lvtn.courseservice.section.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.exception.GlobalExceptionHandler;
import com.lvtn.courseservice.section.dto.*;
import com.lvtn.courseservice.section.service.ClassSectionAdminService;
import com.lvtn.courseservice.section.service.ClassSectionQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ClassSectionControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private ClassSectionQueryService queryService;
    @Mock
    private ClassSectionAdminService adminService;

    @InjectMocks
    private ClassSectionController queryController;
    @InjectMocks
    private ClassSectionAdminController adminController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(queryController, adminController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getSections_returnsPublicCatalogWithSchedules() throws Exception {
        ClassSectionResponse item = new ClassSectionResponse(
                10L, "CS101", "Nhap mon lap trinh", 3, "2026_HK1",
                "GV001", "A101", 60, 1L, List.of(new ScheduleSlotDto(2, 1, 3))
        );
        when(queryService.getSections("2026_HK1", null)).thenReturn(List.of(item));

        mockMvc.perform(get("/api/sections").param("semesterCode", "2026_HK1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data[0].subjectCode").value("CS101"))
                .andExpect(jsonPath("$.data[0].schedules[0].dayOfWeek").value(2));
    }

    @Test
    void adminCreateSection_nonAdmin_returnsForbidden() throws Exception {
        CreateClassSectionRequest request = new CreateClassSectionRequest(
                "CS101", "2026_HK1", "GV001", "A101", 60,
                List.of(new ScheduleSlotDto(2, 1, 3)), "Mo lop moi"
        );

        mockMvc.perform(post("/api/sections/admin")
                        .header("X-User-Id", "2")
                        .header("X-Username", "student1")
                        .header("X-User-Role", "STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminUpdateMaxSeats_blankReason_returnsValidationError() throws Exception {
        UpdateMaxSeatsRequest request = new UpdateMaxSeatsRequest(75, "   ");

        mockMvc.perform(patch("/api/sections/admin/10/max-seats")
                        .header("X-User-Id", "1")
                        .header("X-Username", "admin1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void adminUpdateMaxSeats_validAdmin_returnsUpdatedSection() throws Exception {
        UpdateMaxSeatsRequest request = new UpdateMaxSeatsRequest(75, "Tang si so");
        ClassSectionResponse updated = new ClassSectionResponse(
                10L, "CS101", "Nhap mon lap trinh", 3, "2026_HK1",
                "GV001", "A101", 75, 2L, List.of()
        );
        when(adminService.updateMaxSeats(eq(10L), any(UpdateMaxSeatsRequest.class), eq(1L), eq("admin1"), any()))
                .thenReturn(updated);

        mockMvc.perform(patch("/api/sections/admin/10/max-seats")
                        .header("X-User-Id", "1")
                        .header("X-Username", "admin1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.maxSeats").value(75))
                .andExpect(jsonPath("$.data.version").value(2));
    }
}
