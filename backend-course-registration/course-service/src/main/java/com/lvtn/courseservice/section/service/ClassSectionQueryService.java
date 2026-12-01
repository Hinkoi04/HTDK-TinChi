package com.lvtn.courseservice.section.service;

import com.lvtn.courseservice.section.dto.ClassSectionResponse;

import java.util.List;

// Nghiệp vụ tra cứu lớp học phần công khai
public interface ClassSectionQueryService {

    List<ClassSectionResponse> getSections(String semesterCode, String subjectCode);

    ClassSectionResponse getSectionById(Long sectionId);
}
