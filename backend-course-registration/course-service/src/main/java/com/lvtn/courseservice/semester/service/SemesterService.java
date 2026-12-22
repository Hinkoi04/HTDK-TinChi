package com.lvtn.courseservice.semester.service;

import com.lvtn.courseservice.semester.dto.SemesterResponse;
import com.lvtn.courseservice.semester.dto.UpsertSemesterRequest;

import java.util.List;

// Nghiệp vụ tra cứu và quản lý học kỳ
public interface SemesterService {

    List<SemesterResponse> getOpenSemesters();

    List<SemesterResponse> getAllSemesters();

    SemesterResponse createSemester(UpsertSemesterRequest request);

    SemesterResponse updateSemester(String semesterCode, UpsertSemesterRequest request);
}
