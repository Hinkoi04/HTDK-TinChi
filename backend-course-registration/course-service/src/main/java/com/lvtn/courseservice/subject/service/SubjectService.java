package com.lvtn.courseservice.subject.service;

import com.lvtn.courseservice.subject.dto.SubjectResponse;
import com.lvtn.courseservice.subject.dto.UpsertSubjectRequest;

import java.util.List;

// Nghiệp vụ tra cứu và quản lý môn học
public interface SubjectService {

    List<SubjectResponse> getAllSubjects();

    SubjectResponse createSubject(UpsertSubjectRequest request);

    SubjectResponse updateSubject(String subjectCode, UpsertSubjectRequest request);
}
