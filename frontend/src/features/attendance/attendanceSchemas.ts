import { z } from 'zod';

export const attendanceStatusSchema = z.enum(['PRESENT', 'ABSENT', 'LATE', 'EXCUSED', 'HALF_DAY', 'ON_LEAVE']);

export const attendanceEntrySchema = z.object({
  studentId: z.number().int().positive({ message: 'Student id is required' }),
  status: attendanceStatusSchema.optional(),
  remarks: z.string().max(2000, 'Remarks must be at most 2000 characters').optional(),
});

export const bulkAttendanceSchema = z.object({
  sectionId: z.number().int().positive({ message: 'Section id is required' }),
  attendanceDate: z.string().min(1, 'Attendance date is required'),
  subjectId: z.number().int().positive().optional(),
  defaultStatus: attendanceStatusSchema.optional(),
  entries: z.array(attendanceEntrySchema).min(1, 'At least one attendance entry is required'),
});

export const attendanceUpdateSchema = z.object({
  status: attendanceStatusSchema.optional(),
  remarks: z.string().max(2000, 'Remarks must be at most 2000 characters').optional(),
});

export type AttendanceEntryValues = z.infer<typeof attendanceEntrySchema>;
export type BulkAttendanceValues = z.infer<typeof bulkAttendanceSchema>;
export type AttendanceUpdateValues = z.infer<typeof attendanceUpdateSchema>;
