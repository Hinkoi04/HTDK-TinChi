package com.lvtn.courseservice.semester.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.courseservice.semester.dto.SemesterResponse;
import com.lvtn.courseservice.semester.service.SemesterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

// API tra cứu học kỳ công khai cho sinh viên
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
}
