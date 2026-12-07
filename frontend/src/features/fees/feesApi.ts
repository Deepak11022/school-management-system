import { apiClient } from '../../lib/apiClient';
import type { Page } from '../../types/api';
import type {
  FeeStructure,
  FeeStructureRequest,
  FeeAssignment,
  FeeAssignmentRequest,
  PaymentRequest,
  PaymentResponse,
  ReceiptResponse,
  FeeSummaryResponse,
  PendingFeeResponse,
  OverdueFeeResponse,
  StudentFeeLedgerResponse,
  CollectionReportResponse,
  FeeAssignmentStatusValue,
  FEE_ASSIGNMENT_STATUS_LABELS,
} from './feesTypes';

export const feesApi = {
  getAllFeeStructures: async (params?: { feeType?: string; active?: boolean; page?: number; size?: number }): Promise<Page<FeeStructure>> => {
    const { data } = await apiClient.get<Page<FeeStructure>>('/api/fee-structures', { params });
    return data;
  },
  getFeeStructure: async (id: number): Promise<FeeStructure> => {
    const { data } = await apiClient.get<FeeStructure>(`/api/fee-structures/${id}`);
    return data;
  },
  createFeeStructure: async (request: FeeStructureRequest): Promise<FeeStructure> => {
    const { data } = await apiClient.post<FeeStructure>('/api/fee-structures', request);
    return data;
  },
  updateFeeStructure: async (id: number, request: FeeStructureRequest): Promise<FeeStructure> => {
    const { data } = await apiClient.put<FeeStructure>(`/api/fee-structures/${id}`, request);
    return data;
  },
  getAllFeeAssignments: async (params?: { feeStructureId?: number; studentId?: number; classId?: number; sectionId?: number; status?: string; page?: number; size?: number }): Promise<Page<FeeAssignment>> => {
    const { data } = await apiClient.get<Page<FeeAssignment>>('/api/fee-assignments', { params });
    return data;
  },
  getFeeAssignmentsByStudent: async (studentId: number): Promise<FeeAssignment[]> => {
    const { data } = await apiClient.get<FeeAssignment[]>(`/api/fee-assignments/student/${studentId}`);
    return data;
  },
  createFeeAssignment: async (request: FeeAssignmentRequest): Promise<FeeAssignment> => {
    const { data } = await apiClient.post<FeeAssignment>('/api/fee-assignments', request);
    return data;
  },
  recordPayment: async (request: PaymentRequest): Promise<PaymentResponse> => {
    const { data } = await apiClient.post<PaymentResponse>('/api/payments', request);
    return data;
  },
  getAllPayments: async (params?: { feeAssignmentId?: number; studentId?: number; page?: number; size?: number }): Promise<Page<PaymentResponse>> => {
    const { data } = await apiClient.get<Page<PaymentResponse>>('/api/payments', { params });
    return data;
  },
  getPayment: async (id: number): Promise<PaymentResponse> => {
    const { data } = await apiClient.get<PaymentResponse>(`/api/payments/${id}`);
    return data;
  },
  getPaymentsByStudent: async (studentId: number): Promise<PaymentResponse[]> => {
    const { data } = await apiClient.get<PaymentResponse[]>(`/api/payments/student/${studentId}`);
    return data;
  },
  getReceiptByPayment: async (paymentId: number): Promise<ReceiptResponse> => {
    const { data } = await apiClient.get<ReceiptResponse>(`/api/receipts/payment/${paymentId}`);
    return data;
  },
  getFeeSummary: async (params?: { from?: string; to?: string; classId?: number; sectionId?: number }): Promise<FeeSummaryResponse> => {
    const { data } = await apiClient.get<FeeSummaryResponse>('/api/fee-summary', { params });
    return data;
  },
  getPendingFees: async (params?: { from?: string; to?: string; classId?: number; sectionId?: number }): Promise<PendingFeeResponse[]> => {
    const { data } = await apiClient.get<PendingFeeResponse[]>('/api/fee-assignments/pending', { params });
    return data;
  },
  getOverdueFees: async (params?: { from?: string; to?: string; classId?: number; sectionId?: number }): Promise<OverdueFeeResponse[]> => {
    const { data } = await apiClient.get<OverdueFeeResponse[]>('/api/fee-assignments/overdue', { params });
    return data;
  },
  getStudentFeeLedger: async (studentId: number): Promise<StudentFeeLedgerResponse> => {
    const { data } = await apiClient.get<StudentFeeLedgerResponse>(`/api/student-fee-ledger/${studentId}`);
    return data;
  },
  getCollectionReport: async (params?: { from?: string; to?: string; classId?: number }): Promise<CollectionReportResponse> => {
    const { data } = await apiClient.get<CollectionReportResponse>('/api/collection-report', { params });
    return data;
  },
};

export type {
  FeeStructure,
  FeeStructureRequest,
  FeeAssignment,
  FeeAssignmentRequest,
  PaymentRequest,
  PaymentResponse,
  ReceiptResponse,
  FeeSummaryResponse,
  PendingFeeResponse,
  OverdueFeeResponse,
  StudentFeeLedgerResponse,
  CollectionReportResponse,
  FeeAssignmentStatusValue,
  FEE_ASSIGNMENT_STATUS_LABELS,
};