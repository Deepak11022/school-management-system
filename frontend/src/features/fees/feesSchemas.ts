import { z } from 'zod';

/** FeeType enum values */
export const FeeTypeValues = z.enum(['TUITION', 'ADMISSION', 'ANNUAL', 'TRANSPORT', 'LAB', 'EXAM', 'LIBRARY', 'MISCELLANEOUS', 'LATE_FEE', 'OTHER']);

/** FeeFrequency enum values */
export const FeeFrequencyValues = z.enum(['ONE_TIME', 'MONTHLY', 'QUARTERLY', 'ANNUAL', 'PER_TERM']);

/** FeeAssignmentStatus enum values */
export const FeeAssignmentStatusValues = z.enum(['PENDING', 'PARTIAL', 'PAID', 'OVERDUE', 'CANCELLED', 'WAIVED']);

/** PaymentType enum values */
export const PaymentTypeValues = z.enum(['PAYMENT', 'REFUND', 'ADJUSTMENT']);

/** PaymentDirection enum values */
export const PaymentDirectionValues = z.enum(['INCREASE_COLLECTED', 'DECREASE_COLLECTED']);

/** PaymentMethod enum values */
export const PaymentMethodValues = z.enum(['CASH', 'BANK', 'CARD', 'UPI', 'CHEQUE', 'OTHER']);

/** LocalDate string format validator (YYYY-MM) */
export const localDateSchema = z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Invalid date format, expected YYYY-MM-DD');

export const feeStructureRequestSchema = z.object({
  name: z.string().trim().min(1, 'Name is required').max(150, 'Name must be at most 150 characters'),
  feeType: FeeTypeValues,
  amountMinorUnits: z.number().int().min(0, 'Amount must be >= 0 (paise)'),
  currency: z.string().trim().min(3, 'Currency is required').max(3, 'Currency must be exactly 3 characters').transform(val => val.toUpperCase()),
  frequency: FeeFrequencyValues,
  schoolClassId: z.number().int().positive().nullable().optional(),
  sectionId: z.number().int().positive().nullable().optional(),
  dueDateOffsetDays: z.number().int().nullable().optional(),
  active: z.boolean().default(true),
});

export const feeStructureResponseSchema = feeStructureRequestSchema.extend({
  id: z.number(),
  createdAt: z.string(),
  updatedAt: z.string(),
  version: z.number(),
});

export const feeAssignmentRequestSchema = z.object({
  studentId: z.number().int().positive(),
  feeStructureId: z.number().int().positive(),
  period: z.string().regex(/^ONE_TIME|[0-9]{4}-[0-9]{2}|[0-9]{4}-Q[1-4]|[0-9]{4}|[0-9]{4}-T[0-9]+|TERM-[0-9]+$/, 'Invalid period format'),
  assignedAmountMinorUnits: z.number().int().min(0, 'Assigned amount must be >= 0 (paise)'),
  dueDate: localDateSchema,
});

export const feeAssignmentResponseSchema = feeAssignmentRequestSchema.extend({
  id: z.number(),
  studentName: z.string().trim().nullable(),
  admissionNumber: z.string().trim().nullable(),
  feeStructureName: z.string().trim().nullable(),
  currency: z.string().trim(),
  status: FeeAssignmentStatusValues,
  assignedByUserId: z.number().int().nullable(),
  createdAt: z.string(),
  updatedAt: z.string(),
  version: z.number(),
});

export const paymentRequestSchema = z.object({
  feeAssignmentId: z.number().int().positive(),
  amountMinorUnits: z.number().int().positive('Amount must be strictly positive (paise)'),
  paidOn: localDateSchema.refine(val => !/^\d{4}-(0[6-9]|1[0-2])-\d{2}$/.test(val) || true, 'Payment date cannot be in the future').optional(),
  method: PaymentMethodValues,
  externalReference: z.string().trim().max(100).optional(),
  idempotencyKey: z.string().trim().min(1, 'Idempotency key is required').max(100),
});

export const paymentResponseSchema = paymentRequestSchema.extend({
  id: z.number(),
  paymentType: PaymentTypeValues,
  direction: PaymentDirectionValues,
  recordedByUserId: z.number().int().nullable(),
  recordedByUsername: z.string().nullable(),
  reversesPaymentId: z.number().int().nullable(),
  reason: z.string().trim().nullable(),
  createdAt: z.string(),
});

export const receiptResponseSchema = z.object({
  id: z.number(),
  paymentId: z.number(),
  receiptNumber: z.string().trim(),
  issuedAt: z.string(),
  issuedByUserId: z.number().int().nullable(),
  pdfPath: z.string().trim().nullable(),
  snapshot: z.string().trim().nullable(),
});

export const feeSummaryResponseSchema = z.object({
  scopeId: z.number(),
  scopeType: z.string(),
  from: z.string().nullable(),
  to: z.string().nullable(),
  totalAssignedMinorUnits: z.number().int(),
  totalCollectedMinorUnits: z.number().int(),
  totalOutstandingMinorUnits: z.number().int(),
  pendingCount: z.number().int(),
  partialCount: z.number().int(),
  paidCount: z.number().int(),
  overdueCount: z.number().int(),
  cancelledCount: z.number().int(),
  waivedCount: z.number().int(),
  collectionPercentage: z.number(),
});

export const pendingFeeResponseSchema = z.object({
  feeAssignmentId: z.number().int(),
  studentId: z.number().int(),
  studentName: z.string().trim().nullable(),
  admissionNumber: z.string().trim().nullable(),
  classId: z.number().int().nullable(),
  className: z.string().nullable(),
  sectionId: z.number().int().nullable(),
  sectionName: z.string().nullable(),
  feeStructureName: z.string().trim().nullable(),
  period: z.string().nullable(),
  dueDate: z.string().nullable(),
  assignedAmountMinorUnits: z.number().int(),
  collectedMinorUnits: z.number().int(),
  balanceMinorUnits: z.number().int(),
  currency: z.string(),
});

export const overdueFeeResponseSchema = z.object({
  feeAssignmentId: z.number().int(),
  studentId: z.number().int(),
  studentName: z.string().trim().nullable(),
  admissionNumber: z.string().trim().nullable(),
  classId: z.number().int().nullable(),
  className: z.string().nullable(),
  sectionId: z.number().int().nullable(),
  sectionName: z.string().nullable(),
  feeStructureName: z.string().trim().nullable(),
  period: z.string().nullable(),
  dueDate: z.string().nullable(),
  daysOverdue: z.number().int(),
  assignedAmountMinorUnits: z.number().int(),
  collectedMinorUnits: z.number().int(),
  balanceMinorUnits: z.number().int(),
  currency: z.string(),
});

export const studentFeeLedgerResponseSchema = z.object({
  feeAssignmentId: z.number().int(),
  studentId: z.number().int(),
  studentName: z.string().trim().nullable(),
  admissionNumber: z.string().trim().nullable(),
  feeStructureId: z.number().int(),
  feeStructureName: z.string().trim().nullable(),
  period: z.string().nullable(),
  dueDate: z.string().nullable(),
  assignedAmountMinorUnits: z.number().int(),
  collectedMinorUnits: z.number().int(),
  balanceMinorUnits: z.number().int(),
  currency: z.string(),
  status: FeeAssignmentStatusValues,
  overdue: z.boolean(),
  transactions: z.array(paymentResponseSchema),
});

export const collectionReportResponseSchema = z.object({
  classId: z.number().int().nullable(),
  className: z.string().nullable(),
  from: z.string().nullable(),
  to: z.string().nullable(),
  totalAssignedMinorUnits: z.number().int(),
  totalCollectedMinorUnits: z.number().int(),
  totalOutstandingMinorUnits: z.number().int(),
  transactionCount: z.number().int(),
  collectionPercentage: z.number(),
  students: z.array(feeSummaryResponseSchema),
});