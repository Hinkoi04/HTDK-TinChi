package com.lvtn.courseservice.semester.service;

import com.lvtn.courseservice.semester.dto.SemesterResponse;

import java.util.List;

// Nghiệp vụ tra cứu học kỳ
public interface SemesterService {

    List<SemesterResponse> getOpenSemesters();

    List<SemesterResponse> getAllSemesters();
}
