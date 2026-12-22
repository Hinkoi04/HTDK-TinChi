package com.lvtn.courseservice.semester.service.impl;

import com.lvtn.common.exception.AppException;
import com.lvtn.common.exception.ErrorCode;
import com.lvtn.courseservice.semester.dto.SemesterResponse;
import com.lvtn.courseservice.semester.dto.UpsertSemesterRequest;
import com.lvtn.courseservice.semester.entity.Semester;
import com.lvtn.courseservice.semester.repository.SemesterRepository;
import com.lvtn.courseservice.semester.service.SemesterService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

// Cài đặt nghiệp vụ tra cứu và quản lý học kỳ
@Service
@RequiredArgsConstructor
public class SemesterServiceImpl implements SemesterService {

    private final SemesterRepository semesterRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SemesterResponse> getOpenSemesters() {
        LocalDateTime now = LocalDateTime.now();
        return semesterRepository.findOpenForRegistration(now).stream()
                .map(semester -> SemesterResponse.from(semester, now))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SemesterResponse> getAllSemesters() {
        LocalDateTime now = LocalDateTime.now();
        return semesterRepository.findAll(Sort.by(Sort.Direction.DESC, "registrationOpenAt")).stream()
                .map(semester -> SemesterResponse.from(semester, now))
                .toList();
    }

    @Override
    @Transactional
    public SemesterResponse createSemester(UpsertSemesterRequest request) {
        validateWindow(request);
        String code = request.semesterCode().trim();
        if (semesterRepository.existsById(code)) {
            throw new AppException(ErrorCode.INVALID_STATE, "Mã học kỳ đã tồn tại.");
        }
        Semester saved = semesterRepository.save(Semester.builder()
                .semesterCode(code)
                .semesterName(request.semesterName().trim())
                .registrationOpenAt(request.registrationOpenAt())
                .registrationCloseAt(request.registrationCloseAt())
                .build());
        return SemesterResponse.from(saved, LocalDateTime.now());
    }

    @Override
    @Transactional
    public SemesterResponse updateSemester(String semesterCode, UpsertSemesterRequest request) {
        validateWindow(request);
        String code = semesterCode.trim();
        if (!code.equals(request.semesterCode().trim())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Mã học kỳ trong đường dẫn và nội dung cập nhật không khớp.");
        }
        Semester semester = semesterRepository.findById(code)
                .orElseThrow(() -> new AppException(ErrorCode.SEMESTER_NOT_FOUND));
        semester.setSemesterName(request.semesterName().trim());
        semester.setRegistrationOpenAt(request.registrationOpenAt());
        semester.setRegistrationCloseAt(request.registrationCloseAt());
        return SemesterResponse.from(semesterRepository.save(semester), LocalDateTime.now());
    }

    private void validateWindow(UpsertSemesterRequest request) {
        if (!request.registrationOpenAt().isBefore(request.registrationCloseAt())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Thời điểm mở đăng ký phải trước thời điểm đóng đăng ký.");
        }
    }
}
