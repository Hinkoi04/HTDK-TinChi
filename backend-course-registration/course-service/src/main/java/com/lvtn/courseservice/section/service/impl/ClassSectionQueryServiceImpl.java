package com.lvtn.courseservice.section.service.impl;

import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.section.dto.ClassSectionResponse;
import com.lvtn.courseservice.section.entity.ClassSection;
import com.lvtn.courseservice.section.repository.ClassSectionRepository;
import com.lvtn.courseservice.section.service.ClassSectionQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Cài đặt nghiệp vụ tra cứu lớp học phần công khai
@Service
@RequiredArgsConstructor
public class ClassSectionQueryServiceImpl implements ClassSectionQueryService {

    private final ClassSectionRepository classSectionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ClassSectionResponse> getSections(String semesterCode, String subjectCode) {
        if (semesterCode == null || semesterCode.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Mã học kỳ không được để trống.");
        }
        String normalizedSemester = semesterCode.trim();
        List<ClassSection> sections;
        if (subjectCode != null && !subjectCode.isBlank()) {
            sections = classSectionRepository.findBySemesterAndSubjectWithDetails(
                    normalizedSemester,
                    subjectCode.trim()
            );
        } else {
            sections = classSectionRepository.findBySemesterCodeWithDetails(normalizedSemester);
        }

        return sections.stream()
                .map(ClassSectionResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClassSectionResponse getSectionById(Long sectionId) {
        ClassSection section = classSectionRepository.findByIdWithDetails(sectionId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_SECTION_NOT_FOUND));
        return ClassSectionResponse.from(section);
    }
}
