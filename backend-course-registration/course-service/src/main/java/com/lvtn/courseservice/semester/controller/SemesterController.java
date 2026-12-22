package com.lvtn.courseservice.semester.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.semester.dto.SemesterResponse;
import com.lvtn.courseservice.semester.dto.UpsertSemesterRequest;
import com.lvtn.courseservice.semester.service.SemesterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// API tra cứu và quản lý học kỳ
@RestController
@RequestMapping("/api/semesters")
@RequiredArgsConstructor
public class SemesterController {

    private final SemesterService semesterService;

    @GetMapping("/open")
    public ResponseEntity<ApiResponse<List<SemesterResponse>>> getOpenSemesters(
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.ok(ApiResponse.success(
                "Lấy danh sách học kỳ đang mở đăng ký thành công.",
                semesterService.getOpenSemesters(),
                cid
        ));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SemesterResponse>>> getAllSemesters(
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.ok(ApiResponse.success(
                "Lấy danh sách học kỳ thành công.",
                semesterService.getAllSemesters(),
                cid
        ));
    }

    @PostMapping("/admin")
    public ResponseEntity<ApiResponse<SemesterResponse>> createSemester(
            @Valid @RequestBody UpsertSemesterRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        assertAdmin(roleHeader);
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo học kỳ thành công.", semesterService.createSemester(request), cid));
    }

    @PutMapping("/admin/{semesterCode}")
    public ResponseEntity<ApiResponse<SemesterResponse>> updateSemester(
            @PathVariable String semesterCode,
            @Valid @RequestBody UpsertSemesterRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        assertAdmin(roleHeader);
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.ok(ApiResponse.success("Cập nhật học kỳ thành công.",
                semesterService.updateSemester(semesterCode, request), cid));
    }

    private void assertAdmin(String roleHeader) {
        if (!"ADMIN".equalsIgnoreCase(roleHeader != null ? roleHeader.trim() : "")) {
            throw new AppException(ErrorCode.FORBIDDEN, "Chỉ Admin mới có quyền quản lý học kỳ.");
        }
    }
}
