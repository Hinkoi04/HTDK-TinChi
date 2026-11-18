package com.lvtn.authservice.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.authservice.user.dto.ResetPasswordRequest;
import com.lvtn.authservice.user.service.UserService;
import com.lvtn.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Unit test cho UserAdminController
@ExtendWith(MockitoExtension.class)
class UserAdminControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock private UserService userService;
    @InjectMocks private UserAdminController userAdminController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userAdminController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void lockUser_returnsOk() throws Exception {
        doNothing().when(userService).lockUser(1L, "vi pham");

        mockMvc.perform(post("/api/auth/admin/users/1/lock")
                        .param("reason", "vi pham"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"));

        verify(userService).lockUser(1L, "vi pham");
    }

    @Test
    void resetPassword_returnsOk() throws Exception {
        doNothing().when(userService).resetPassword(1L, "newPass123");
        ResetPasswordRequest req = new ResetPasswordRequest("newPass123");

        mockMvc.perform(post("/api/auth/admin/users/1/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"));
    }
}
