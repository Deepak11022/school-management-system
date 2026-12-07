/** Examination Management — API Client */
import { apiClient } from '../../lib/apiClient';
import type {
  Examination,
  ExamSubject,
  ExamType,
  ExamStatus,
} from './examinationTypes';

// --- Academic Year endpoints ---

export interface AcademicYearResponse {
  id: number;
  label: string;
  startDate: string;
  endDate: string;
  active: boolean;
}

export const academicYearsApi = {
  list: async (): Promise<AcademicYearResponse[]> => {
    const { data } = await apiClient.get('/api/academic-years');
    return data;
  },
  create: async (payload: {
    label: string;
    startDate: string;
    endDate: string;
    active: boolean;
  }): Promise<AcademicYearResponse> => {
    const { data } = await apiClient.post('/api/academic-years', payload);
    return data;
  },
};

// --- Examination endpoints ---

export interface ExaminationListItem {
  id: number;
  name: string;
  code: string;
  examType: string;
  academicYearLabel: string;
  className?: string;
  sectionName?: string;
  status: string;
  publishedAt?: string;
}

export const examinationsApi = {
  list: async (params?: { academicYearId?: number; status?: string; examType?: string }): Promise<ExaminationListItem[]> => {
    const { data } = await apiClient.get('/api/exams', { params });
    return data;
  },
  get: async (id: number): Promise<Examination> => {
    const { data } = await apiClient.get(`/api/exams/${id}`);
    return data;
  },
  create: async (payload: {
    name: string;
    code: string;
    examType: ExamType;
    academicYearId: number;
    classId?: number;
    sectionId?: number;
    status: ExamStatus;
    remarks?: string;
  }): Promise<Examination> => {
    const { data } = await apiClient.post('/api/exams', payload);
    return data;
  },
  update: async (id: number, payload: {
    name?: string;
    code?: string;
    examType?: ExamType;
    status?: ExamStatus;
    remarks?: string;
  }): Promise<Examination> => {
    const { data } = await apiClient.put(`/api/exams/${id}`, payload);
    return data;
  },
  delete: async (id: number): Promise<void> => {
    await apiClient.delete(`/api/exams/${id}`);
  },
};

// --- Exam Subject endpoints ---

export interface ExamSubjectFormValues {
  subjectId: number;
  examDate: string;     // ISO date string
  startTime: string;    // HH:MM
  endTime: string;      // HH:MM
  durationMinutes: number;
  maxMarks: number;
  passMarks: number;
  room?: string;
  remarks?: string;
}

export const examSubjectsApi = {
  list: async (examinationId: number): Promise<ExamSubject[]> => {
    const { data } = await apiClient.get(`/api/exams/${examinationId}/subjects`);
    return data;
  },
  create: async (payload: ExamSubjectFormValues): Promise<ExamSubject> => {
    const { data } = await apiClient.post(`/api/exams/${payload.subjectId}/subjects`, payload);
    return data;
  },
  update: async (examinationId: number, subjectId: number, payload: ExamSubjectFormValues): Promise<ExamSubject> => {
    const { data } = await apiClient.put(`/api/exams/${examinationId}/subjects/${subjectId}`, payload);
    return data;
  },
  delete: async (examinationId: number, subjectId: number): Promise<void> => {
    await apiClient.delete(`/api/exams/${examinationId}/subjects/${subjectId}`);
  },
};

// --- Mark Entry endpoints ---

export interface MarkEntryRequest {
  studentId: number;
  isAbsent: boolean;
  marksObtained?: number;
  remarks?: string;
}

export interface StudentMarkResponse {
  id: number;
  examSubjectId: number;
  examinationId: number;
  examinationName: string;
  subjectId: number;
  subjectName: string;
  studentId: number;
  studentName: string;
  admissionNumber: string;
  marksObtained: number;
  maxMarks: number;
  passMarks: number;
  absent: boolean;
  grade: string;
  passed: boolean;
  remarks?: string;
  enteredAt: string;
  publishedAt?: string;
}

export const marksApi = {
  listByExamination: async (examinationId: number): Promise<StudentMarkResponse[]> => {
    const { data } = await apiClient.get(`/api/marks/exam/${examinationId}`);
    return data;
  },
  entry: async (payload: MarkEntryRequest): Promise<StudentMarkResponse> => {
    const { data } = await apiClient.post('/api/marks', payload);
    return data;
  },
  get: async (studentId: number, examinationId: number): Promise<StudentMarkResponse> => {
    const { data } = await apiClient.get(`/api/marks/student/${studentId}/exam/${examinationId}`);
    return data;
  },
  update: async (payload: MarkEntryRequest): Promise<StudentMarkResponse> => {
    const { data } = await apiClient.put('/api/marks', payload);
    return data;
  },
};

// --- Student Results endpoints ---

export interface ResultSummaryResponse {
  examinationId: number;
  examinationName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
}

export interface StudentResultResponse {
  studentId: number;
  studentName: string;
  admissionNumber: string;
  examinationId: number;
  examinationName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  published: boolean;
  subjects: StudentMarkResponse[];
  examinations: { examinationId: number; examinationName: string; academicYearLabel: string }[];
}

export const resultsApi = {
  listStudent: async (examinationIds?: number[]): Promise<StudentResultResponse> => {
    const { data } = await apiClient.get('/api/results/student', { params: { examinationIds: (examinationIds || []).join(',') } });
    return data;
  },
  getPublished: async (examinationId: number): Promise<StudentResultResponse> => {
    const { data } = await apiClient.get(`/api/results/student/published?examinationId=${examinationId}`);
    return data;
  },
};

// --- Examination Reports (Report Cards) ---

export interface ReportCardResponse {
  studentId: number;
  studentName: string;
  admissionNumber: string;
  className: string;
  sectionName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  examinations: {
    examinationId: number;
    examinationName: string;
    academicYearLabel: string;
    totalMarksObtained: number;
    totalMaxMarks: number;
    percentage: number;
    grade: string;
    passed: boolean;
    published: boolean;
    subjects: {
      subjectId: number;
      subjectName: string;
      code: string;
      maxMarks: number;
      passMarks: number;
      marksObtained: number;
      absent: boolean;
      grade: string;
      passed: boolean;
    }[];
  }[];
}

export const examinationReportsApi = {
  getReportCard: async (studentId: number): Promise<ReportCardResponse> => {
    const { data } = await apiClient.get(`/api/reports/cards/student/${studentId}`);
    return data;
  },
  getPublishedReports: async (): Promise<ReportCardResponse[]> => {
    const { data } = await apiClient.get('/api/reports/cards/published');
    return data;
  },
};