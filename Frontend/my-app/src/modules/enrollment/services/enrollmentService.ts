import { apiRequest } from '../../../shared/api/apiClient';
import type { EnrollmentAccepted, EnrollmentStatusItem } from '../types/enrollment.types';

export const enrollmentService = {
  enroll(classSectionId: number, semesterCode: string): Promise<EnrollmentAccepted> {
    return apiRequest<EnrollmentAccepted>('/api/enrollments', {
      method: 'POST',
      body: JSON.stringify({ classSectionId, semesterCode }),
    });
  },

  cancel(classSectionId: number, semesterCode: string, reason?: string): Promise<EnrollmentAccepted> {
    const params = new URLSearchParams({ semesterCode });
    if (reason && reason.trim()) {
      params.set('reason', reason.trim());
    }
    return apiRequest<EnrollmentAccepted>(`/api/enrollments/${classSectionId}?${params.toString()}`, {
      method: 'DELETE',
    });
  },

  getStatus(requestId: string): Promise<EnrollmentStatusItem> {
    return apiRequest<EnrollmentStatusItem>(`/api/enrollments/status/${encodeURIComponent(requestId)}`);
  },
};
