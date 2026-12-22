package com.lvtn.courseservice.subject.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.subject.dto.SubjectResponse;
import com.lvtn.courseservice.subject.dto.UpsertSubjectRequest;
import com.lvtn.courseservice.subject.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// API tra cứu và quản lý môn học
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    @GetMapping("/subjects")
    public ResponseEntity<ApiResponse<List<SubjectResponse>>> getAllSubjects(
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách môn học thành công.", subjectService.getAllSubjects(), cid));
    }

    @PostMapping("/admin/subjects")
    public ResponseEntity<ApiResponse<SubjectResponse>> createSubject(
            @Valid @RequestBody UpsertSubjectRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        assertAdmin(roleHeader);
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo môn học thành công.", subjectService.createSubject(request), cid));
    }

    @PutMapping("/admin/subjects/{subjectCode}")
    public ResponseEntity<ApiResponse<SubjectResponse>> updateSubject(
            @PathVariable String subjectCode,
            @Valid @RequestBody UpsertSubjectRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        assertAdmin(roleHeader);
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.ok(ApiResponse.success("Cập nhật môn học thành công.",
                subjectService.updateSubject(subjectCode, request), cid));
    }

    private void assertAdmin(String roleHeader) {
        if (!"ADMIN".equalsIgnoreCase(roleHeader != null ? roleHeader.trim() : "")) {
            throw new AppException(ErrorCode.FORBIDDEN, "Chỉ Admin mới có quyền quản lý môn học.");
        }
    }
}
