package com.lvtn.courseservice.subject.service.impl;

import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.subject.dto.SubjectResponse;
import com.lvtn.courseservice.subject.dto.UpsertSubjectRequest;
import com.lvtn.courseservice.subject.entity.Subject;
import com.lvtn.courseservice.subject.repository.SubjectRepository;
import com.lvtn.courseservice.subject.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Cài đặt nghiệp vụ tra cứu và quản lý môn học
@Service
@RequiredArgsConstructor
public class SubjectServiceImpl implements SubjectService {

    private final SubjectRepository subjectRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponse> getAllSubjects() {
        return subjectRepository.findAll(Sort.by(Sort.Direction.ASC, "subjectCode")).stream()
                .map(SubjectResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public SubjectResponse createSubject(UpsertSubjectRequest request) {
        String code = request.subjectCode().trim();
        if (subjectRepository.existsById(code)) {
            throw new AppException(ErrorCode.INVALID_STATE, "Mã môn học đã tồn tại.");
        }
        Subject saved = subjectRepository.save(Subject.builder()
                .subjectCode(code)
                .subjectName(request.subjectName().trim())
                .credits(request.credits())
                .build());
        return SubjectResponse.from(saved);
    }

    @Override
    @Transactional
    public SubjectResponse updateSubject(String subjectCode, UpsertSubjectRequest request) {
        String code = subjectCode.trim();
        if (!code.equals(request.subjectCode().trim())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Mã môn học trong đường dẫn và nội dung cập nhật không khớp.");
        }
        Subject subject = subjectRepository.findById(code)
                .orElseThrow(() -> new AppException(ErrorCode.SUBJECT_NOT_FOUND));
        subject.setSubjectName(request.subjectName().trim());
        subject.setCredits(request.credits());
        return SubjectResponse.from(subjectRepository.save(subject));
    }
}
