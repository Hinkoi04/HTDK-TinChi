package com.lvtn.courseservice.subject.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.common.exception.GlobalExceptionHandler;
import com.lvtn.courseservice.subject.dto.SubjectResponse;
import com.lvtn.courseservice.subject.dto.UpsertSubjectRequest;
import com.lvtn.courseservice.subject.service.SubjectService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SubjectControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private SubjectService subjectService;
    @InjectMocks
    private SubjectController subjectController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(subjectController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllSubjects_returnsOk() throws Exception {
        when(subjectService.getAllSubjects()).thenReturn(List.of(new SubjectResponse("CS101", "Lap trinh", 3)));

        mockMvc.perform(get("/api/courses/subjects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data[0].subjectCode").value("CS101"));
    }

    @Test
    void createSubject_admin_returnsCreated() throws Exception {
        UpsertSubjectRequest req = new UpsertSubjectRequest("CS102", "Cau truc du lieu", 4);
        when(subjectService.createSubject(any())).thenReturn(new SubjectResponse("CS102", "Cau truc du lieu", 4));

        mockMvc.perform(post("/api/courses/admin/subjects")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.subjectCode").value("CS102"));
    }

    @Test
    void createSubject_nonAdmin_returnsForbidden() throws Exception {
        UpsertSubjectRequest req = new UpsertSubjectRequest("CS102", "Cau truc du lieu", 4);

        mockMvc.perform(post("/api/courses/admin/subjects")
                        .header("X-User-Role", "STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
