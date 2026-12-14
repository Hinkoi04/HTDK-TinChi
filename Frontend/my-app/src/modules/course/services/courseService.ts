import { apiRequest } from '../../../shared/api/apiClient';
import type {
  ClassSectionItem,
  CreateClassSectionPayload,
  SemesterItem,
  UpdateMaxSeatsPayload,
} from '../types/course.types';

export const courseService = {
  getOpenSemesters(): Promise<SemesterItem[]> {
    return apiRequest<SemesterItem[]>('/api/semesters/open');
  },

  getAllSemesters(): Promise<SemesterItem[]> {
    return apiRequest<SemesterItem[]>('/api/semesters');
  },

  getSections(semesterCode: string, subjectCode?: string): Promise<ClassSectionItem[]> {
    const params = new URLSearchParams({ semesterCode });
    if (subjectCode && subjectCode.trim()) {
      params.set('subjectCode', subjectCode.trim());
    }
    return apiRequest<ClassSectionItem[]>(`/api/sections?${params.toString()}`);
  },

  createSection(payload: CreateClassSectionPayload): Promise<ClassSectionItem> {
    return apiRequest<ClassSectionItem>('/api/sections/admin', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  updateMaxSeats(sectionId: number, payload: UpdateMaxSeatsPayload): Promise<ClassSectionItem> {
    return apiRequest<ClassSectionItem>(`/api/sections/admin/${sectionId}/max-seats`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    });
  },
};
