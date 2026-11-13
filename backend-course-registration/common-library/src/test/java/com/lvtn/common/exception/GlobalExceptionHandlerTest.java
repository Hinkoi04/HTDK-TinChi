package com.lvtn.common.exception;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.config.CommonLibraryAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsApplicationExceptionToConfiguredStatusAndCorrelationId() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Correlation-Id", "request-123");

        ResponseEntity<ApiResponse<Void>> response = handler.handleAppException(
                new AppException(ErrorCode.CLASS_FULL),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("CLASS_FULL");
        assertThat(response.getBody().message()).isEqualTo(ErrorCode.CLASS_FULL.getMessage());
        assertThat(response.getBody().correlationId()).isEqualTo("request-123");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void hidesUnexpectedExceptionDetailsAndGeneratesCorrelationIdWhenMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        ResponseEntity<ApiResponse<Void>> response = handler.handleUnexpectedException(
                new IllegalStateException("database password"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
        assertThat(response.getBody().message()).doesNotContain("database password");
        assertThat(response.getBody().correlationId()).isNotBlank();
    }

    @Test
    void replacesUnsafeCorrelationId() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Correlation-Id", "invalid\nvalue");

        ResponseEntity<ApiResponse<Void>> response = handler.handleAppException(
                new AppException(ErrorCode.TOKEN_REVOKED),
                request
        );

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().correlationId()).matches("[0-9a-f-]{36}");
    }

    @Test
    void returnsVietnameseValidationMessageInsteadOfFrameworkDefault() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        BindException exception = new BindException(new Object(), "request");
        exception.addError(new FieldError("request", "subjectCode", "must not be blank"));

        ResponseEntity<ApiResponse<Void>> response = handler.handleBindException(exception, request);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Trường subjectCode không hợp lệ.");
    }

    @Test
    void registersAdviceThroughSpringBootAutoConfiguration() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(CommonLibraryAutoConfiguration.class))
                .run(context -> assertThat(context).hasSingleBean(GlobalExceptionHandler.class));
    }
}
