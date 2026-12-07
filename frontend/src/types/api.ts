/** Mirrors backend DTOs. Only fields actually present in the Java records. */
export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT' | 'PARENT';

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors: Record<string, string> | null;
}

export interface UserResponse {
  id: number;
  username: string;
  email: string;
  role: Role;
  active: boolean;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMs: number;
  user: UserResponse;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
}

/** Minimal Spring Page<T> shape used by the backend. */
export interface Page<T> {
  content: T[];
  totalElements: number;
  number: number;
  size: number;
  empty: boolean;
}

// ---------- Students ----------

export interface Student {
  id: number;
  admissionNumber: string;
  rollNumber: string | null;
  firstName: string;
  lastName: string | null;
  dateOfBirth: string | null;
  gender: string | null;
  fatherName: string | null;
  motherName: string | null;
  admissionDate: string | null;
  phone: string | null;
  email: string | null;
  address: string | null;
  sectionId: number | null;
  sectionName: string | null;
  academicYearId: number | null;
  academicYearName: string | null;
  userId: number | null;
  guardianName: string | null;
  guardianPhone: string | null;
  createdAt: string;
}

export interface StudentRequest {
  admissionNumber: string;
  rollNumber?: string | null;
  firstName: string;
  lastName?: string | null;
  dateOfBirth?: string | null;
  gender?: string | null;
  fatherName?: string | null;
  motherName?: string | null;
  admissionDate?: string | null;
  phone?: string | null;
  email?: string | null;
  address?: string | null;
  sectionId?: number | null;
  academicYearId?: number | null;
  guardianName?: string | null;
  guardianPhone?: string | null;
  userId?: number | null;
}

// ---------- Teachers ----------

export interface Teacher {
  id: number;
  employeeId: string;
  firstName: string;
  lastName: string | null;
  email: string | null;
  phone: string | null;
  qualification: string | null;
  joiningDate: string | null;
  active: boolean;
  userId: number | null;
  sectionIds: number[];
  subjectIds: number[];
  createdAt: string;
}

export interface TeacherRequest {
  employeeId: string;
  firstName: string;
  lastName?: string | null;
  email?: string | null;
  phone?: string | null;
  qualification?: string | null;
  joiningDate?: string | null;
  userId?: number | null;
  username?: string | null;
  userEmail?: string | null;
  password?: string | null;
}

// ---------- Academic structure ----------

export interface SchoolClass {
  id: number;
  className: string;
}

export interface SchoolClassRequest {
  className: string;
}

export interface Section {
  id: number;
  sectionName: string;
  classId: number;
  className: string | null;
}

export interface SectionRequest {
  classId: number;
  sectionName: string;
}

export interface Subject {
  id: number;
  subjectName: string;
  subjectCode: string | null;
}

export interface SubjectRequest {
  subjectName: string;
  subjectCode?: string | null;
}

export interface AssignSectionsRequest {
  sectionIds: number[];
}

export interface AssignSubjectsRequest {
  subjectIds: number[];
}

export interface AcademicYear {
  id: number;
  label: string;
  startDate?: string | null;
  endDate?: string | null;
  active?: boolean;
}

