package com.lvtn.authservice.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvtn.authservice.auth.dto.LoginRequest;
import com.lvtn.authservice.auth.dto.LoginResponse;
import com.lvtn.authservice.auth.dto.LogoutRequest;
import com.lvtn.authservice.auth.dto.RefreshTokenRequest;
import com.lvtn.authservice.auth.dto.UserSummaryDto;
import com.lvtn.authservice.auth.service.AuthService;
import com.lvtn.authservice.user.entity.UserRole;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // Gửi yêu cầu đăng nhập hợp lệ và nhận về mã trạng thái SUCCESS
    @Test
    void loginApiSuccessTest() throws Exception {
        UserSummaryDto summary = new UserSummaryDto(1L, "student1", "Nguyen Van A", UserRole.STUDENT, "SV001");
        LoginResponse response = LoginResponse.of("mock.jwt", "raw_refresh", 900L, false, summary);

        when(authService.login(any(LoginRequest.class), anyString())).thenReturn(response);

        LoginRequest request = new LoginRequest("student1", "password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Correlation-Id", "corr-test-123")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Đăng nhập thành công."))
                .andExpect(jsonPath("$.correlationId").value("corr-test-123"))
                .andExpect(jsonPath("$.data.accessToken").value("mock.jwt"))
                .andExpect(jsonPath("$.data.user.username").value("student1"));
    }

    // Kiểm tra dữ liệu đầu vào không hợp lệ trả về lỗi VALIDATION_ERROR
    @Test
    void loginApiValidationFailureTest() throws Exception {
        LoginRequest invalidRequest = new LoginRequest("", "");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    // Refresh token thành công
    @Test
    void refreshTokenSuccessTest() throws Exception {
        UserSummaryDto summary = new UserSummaryDto(1L, "student1", "Nguyen Van A", UserRole.STUDENT, "SV001");
        LoginResponse response = LoginResponse.of("new.jwt", "new.refresh", 900L, false, summary);

        when(authService.refresh("dummy-refresh-token")).thenReturn(response);

        RefreshTokenRequest request = new RefreshTokenRequest("dummy-refresh-token");

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.accessToken").value("new.jwt"));
    }

    // Logout thành công
    @Test
    void logoutSuccessTest() throws Exception {
        LogoutRequest request = new LogoutRequest("dummy-refresh-token");

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"));
    }
}
