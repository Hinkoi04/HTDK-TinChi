export interface SemesterItem {
  semesterCode: string;
  semesterName: string;
  registrationOpenAt: string;
  registrationCloseAt: string;
  registrationOpen: boolean;
}

export interface ScheduleSlot {
  dayOfWeek: number;
  startPeriod: number;
  endPeriod: number;
}

export interface ClassSectionItem {
  id: number;
  subjectCode: string;
  subjectName: string;
  credits: number;
  semesterCode: string;
  lecturerId: string;
  room: string | null;
  maxSeats: number;
  version: number;
  schedules: ScheduleSlot[];
}

export interface CreateClassSectionPayload {
  subjectCode: string;
  semesterCode: string;
  lecturerId: string;
  room?: string;
  maxSeats: number;
  schedules: ScheduleSlot[];
  reason: string;
}

export interface UpdateMaxSeatsPayload {
  maxSeats: number;
  reason: string;
}
