package com.lvtn.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Yêu cầu không hợp lệ."),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Dữ liệu yêu cầu không hợp lệ."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Yêu cầu xác thực."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Thông tin đăng nhập không chính xác."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Mã truy cập đã hết hạn."),
    TOKEN_REVOKED(HttpStatus.UNAUTHORIZED, "Mã xác thực đã bị thu hồi."),
    REFRESH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "Mã làm mới không hợp lệ."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tài nguyên yêu cầu."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng."),
    STUDENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy sinh viên."),
    SUBJECT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy môn học."),
    SEMESTER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy học kỳ."),
    CLASS_SECTION_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy lớp học phần."),
    ENROLLMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy thông tin đăng ký."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "Tài khoản hiện đang tạm khóa."),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "Tài khoản đã bị vô hiệu hóa."),
    CLASS_FULL(HttpStatus.CONFLICT, "Lớp học phần đã đủ sĩ số."),
    SCHEDULE_CONFLICT(HttpStatus.CONFLICT, "Lịch học bị trùng với một lớp học phần khác."),
    DUPLICATE_SUBJECT(HttpStatus.CONFLICT, "Sinh viên đã đăng ký môn học này trong học kỳ."),
    ALREADY_ENROLLED(HttpStatus.CONFLICT, "Sinh viên đã đăng ký lớp học phần này."),
    NOT_ENROLLED(HttpStatus.CONFLICT, "Sinh viên chưa đăng ký lớp học phần này."),
    DUPLICATE_REQUEST(HttpStatus.CONFLICT, "Yêu cầu tương tự đang được xử lý."),
    REGISTRATION_CLOSED(HttpStatus.CONFLICT, "Hiện không trong thời gian đăng ký học kỳ này."),
    INVALID_STATE(HttpStatus.CONFLICT, "Trạng thái hiện tại không cho phép thực hiện thao tác này."),
    PREREQ_MISSING(HttpStatus.UNPROCESSABLE_CONTENT, "Sinh viên chưa hoàn thành các môn học tiên quyết."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi không mong muốn.");

    private final HttpStatus httpStatus;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public String getCode() {
        return name();
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
