package com.lvtn.authservice.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.authservice.user.dto.CreateUserRequest;
import com.lvtn.authservice.user.dto.ResetPasswordRequest;
import com.lvtn.authservice.user.dto.UserAdminResponse;
import com.lvtn.authservice.user.entity.UserRole;
import com.lvtn.authservice.user.entity.UserStatus;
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

import java.util.List;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
                        .header("X-User-Role", "ADMIN")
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
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"));
    }

    @Test
    void listUsers_admin_returnsOk() throws Exception {
        UserAdminResponse item = new UserAdminResponse(
                2L, "student1", "Nguyen Van A", UserRole.STUDENT, "SV001",
                UserStatus.ACTIVE, 0, false, null, null
        );
        when(userService.listUsers(UserRole.STUDENT)).thenReturn(List.of(item));

        mockMvc.perform(get("/api/auth/admin/users")
                        .param("role", "STUDENT")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data[0].username").value("student1"));
    }

    @Test
    void createUser_nonAdmin_returnsForbidden() throws Exception {
        CreateUserRequest req = new CreateUserRequest("student2", "pass1234", "Tran Van B", UserRole.STUDENT, "SV002");

        mockMvc.perform(post("/api/auth/admin/users")
                        .header("X-User-Role", "STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
