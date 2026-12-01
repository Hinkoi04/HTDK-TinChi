package com.lvtn.courseservice.semester.service.impl;

import com.lvtn.courseservice.semester.dto.SemesterResponse;
import com.lvtn.courseservice.semester.repository.SemesterRepository;
import com.lvtn.courseservice.semester.service.SemesterService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

// Cài đặt nghiệp vụ tra cứu học kỳ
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
}
