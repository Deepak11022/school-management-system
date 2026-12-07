/**
 * Frontend mirrors of the backend attendance DTOs (Phase 5 attendance).
 * Field names/structure follow the Java records exactly - no invented fields.
 */

export const ATTENDANCE_STATUSES = ['PRESENT', 'ABSENT', 'LATE', 'EXCUSED', 'HALF_DAY', 'ON_LEAVE'] as const;

export type AttendanceStatusValue = (typeof ATTENDANCE_STATUSES)[number];

export const ATTENDANCE_STATUS_LABELS: Record<AttendanceStatusValue, string> = {
  PRESENT: 'Present',
  ABSENT: 'Absent',
  LATE: 'Late',
  EXCUSED: 'Excused',
  HALF_DAY: 'Half day',
  ON_LEAVE: 'On leave',
};

export interface Attendance {
  id: number;
  studentId: number;
  studentName: string | null;
  admissionNumber: string | null;
  sectionId: number;
  sectionName: string | null;
  classId: number | null;
  className: string | null;
  subjectId: number | null;
  subjectName: string | null;
  markedByUserId: number | null;
  markedByUsername: string | null;
  attendanceDate: string;
  status: AttendanceStatusValue;
  remarks: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  version: number;
}

export interface AttendanceRequest {
  studentId: number;
  sectionId: number;
  subjectId?: number | null;
  attendanceDate: string;
  status?: AttendanceStatusValue;
  remarks?: string | null;
}

export interface AttendanceUpdateRequest {
  status?: AttendanceStatusValue;
  remarks?: string | null;
}

export interface BulkAttendanceEntry {
  studentId: number;
  status?: AttendanceStatusValue;
  remarks?: string | null;
}

export interface BulkAttendanceRequest {
  sectionId: number;
  attendanceDate: string;
  subjectId?: number | null;
  defaultStatus?: AttendanceStatusValue;
  entries: BulkAttendanceEntry[];
}

export interface BulkAttendanceResultResponse {
  sectionId: number;
  attendanceDate: string;
  total: number;
  marked: number;
  duplicates: string[];
  failed: string[];
}

export interface AttendanceSummary {
  scopeId: number;
  scopeType: string;
  from: string | null;
  to: string | null;
  total: number;
  present: number;
  absent: number;
  late: number;
  excused: number;
  halfDay: number;
  onLeave: number;
  attendancePercentage: number;
}
