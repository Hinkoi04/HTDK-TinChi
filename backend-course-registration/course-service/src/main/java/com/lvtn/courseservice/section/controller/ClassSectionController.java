package com.lvtn.courseservice.section.controller;

import com.lvtn.common.api.ApiResponse;
import com.lvtn.courseservice.section.dto.ClassSectionResponse;
import com.lvtn.courseservice.section.service.ClassSectionQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// API tra cứu lớp học phần công khai cho sinh viên
@RestController
@RequestMapping("/api/sections")
@RequiredArgsConstructor
public class ClassSectionController {

    private final ClassSectionQueryService classSectionQueryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClassSectionResponse>>> getSections(
            @RequestParam String semesterCode,
            @RequestParam(required = false) String subjectCode,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.ok(ApiResponse.success(
                "Lấy danh sách lớp học phần thành công.",
                classSectionQueryService.getSections(semesterCode, subjectCode),
                cid
        ));
    }

    @GetMapping("/{sectionId}")
    public ResponseEntity<ApiResponse<ClassSectionResponse>> getSectionById(
            @PathVariable Long sectionId,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        String cid = (correlationId != null && !correlationId.isBlank()) ? correlationId : UUID.randomUUID().toString();
        return ResponseEntity.ok(ApiResponse.success(
                "Lấy chi tiết lớp học phần thành công.",
                classSectionQueryService.getSectionById(sectionId),
                cid
        ));
    }
}
