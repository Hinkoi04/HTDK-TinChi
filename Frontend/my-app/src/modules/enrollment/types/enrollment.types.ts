export type EnrollmentActionType = 'ENROLL' | 'CANCEL';

export interface EnrollmentAccepted {
  requestId: string;
  studentId: string;
  classSectionId: number;
  semesterCode: string;
  actionType: EnrollmentActionType;
  status: string;
  acceptedAt: string;
}

export interface EnrollmentStatusItem {
  requestId: string;
  studentId: string;
  classSectionId: number;
  semesterCode: string;
  status: 'PENDING' | 'SUCCESS' | 'FAILED' | string;
  failureCode: string | null;
  failureReason: string | null;
  updatedAt: string;
}
