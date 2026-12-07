/** Frontend mirrors of the backend fee DTOs (Phase 8 fees). Field names/structure follow the Java records exactly. */

/** FeeAssignmentStatus enum values. */
export const FEE_ASSIGNMENT_STATUS_LABELS: Record<string, string> = {
  PENDING: 'Pending',
  PARTIAL: 'Partial',
  PAID: 'Paid',
  OVERDUE: 'Overdue',
  CANCELLED: 'Cancelled',
  WAIVED: 'Waived',
};

/** FeeAssignmentStatus value type. */
export type FeeAssignmentStatusValue = string;

/** Money conversion helper. */
export function paiseToInr(paise: number | null | undefined): string {
  if (paise == null || paise === undefined) return '—';
  const rupees = paise / 100;
  return `₹${rupees.toFixed(2)}`;
}

/** Frontend mirrors of the backend fee DTOs (Phase 8 fees). Field names/structure follow the Java records exactly. */
export interface FeeStructure {
  id: number;
  name: string;
  feeType: string; // FeeType enum value: TUITION|ADMISSION|ANNUAL|TRANSPORT|LAB|EXAM|LIBRARY|MISCELLANEOUS|LATE_FEE|OTHER
  amountMinorUnits: number; // integer paise
  currency: string; // INR
  frequency: string; // FeeFrequency enum value: ONE_TIME|MONTHLY|QUARTERLY|ANNUAL|PER_TERM
  schoolClassId: number | null;
  className: string | null;
  sectionId: number | null;
  sectionName: string | null;
  dueDateOffsetDays: number | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
  version: number;
}

export interface FeeStructureRequest {
  name: string;
  feeType: string;
  amountMinorUnits: number;
  currency: string;
  frequency: string;
  schoolClassId: number | null;
  sectionId: number | null;
  dueDateOffsetDays: number | null;
  active: boolean;
}

export interface FeeStructureResponse {
  id: number;
  name: string;
  feeType: string;
  amountMinorUnits: number;
  currency: string;
  frequency: string;
  schoolClassId: number | null;
  className: string | null;
  sectionId: number | null;
  sectionName: string | null;
  dueDateOffsetDays: number | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
  version: number;
}

// ---------- Fee Assignment ----------

export interface FeeAssignment {
  id: number;
  studentId: number;
  studentName: string | null;
  admissionNumber: string | null;
  feeStructureId: number;
  feeStructureName: string | null;
  period: string; // FeePeriod pattern: ONE_TIME|YYYY-MM|YYYY-Qn|YYYY|YYYY-Tn|TERM-N
  assignedAmountMinorUnits: number;
  currency: string;
  dueDate: string; // LocalDate as string YYYY-MM-DD
  status: string; // FeeAssignmentStatus: PENDING|PARTIAL|PAID|OVERDUE|CANCELLED|WAIVED
  assignedByUserId: number | null;
  createdAt: string;
  updatedAt: string;
  version: number;
}

export interface FeeAssignmentRequest {
  studentId: number;
  feeStructureId: number;
  period: string;
  assignedAmountMinorUnits: number;
  dueDate: string; // LocalDate as string YYYY-MM-DD
}

export interface FeeAssignmentResponse {
  id: number;
  studentId: number;
  studentName: string | null;
  admissionNumber: string | null;
  feeStructureId: number;
  feeStructureName: string | null;
  period: string;
  assignedAmountMinorUnits: number;
  currency: string;
  dueDate: string;
  status: string;
  assignedByUserId: number | null;
  createdAt: string;
  updatedAt: string;
  version: number;
}

// ---------- Payment ----------

export interface Payment {
  id: number;
  feeAssignmentId: number;
  studentId: number;
  amountMinorUnits: number;
  currency: string;
  paymentType: string; // PaymentType: PAYMENT|REFUND|ADJUSTMENT
  direction: string; // PaymentDirection: INCREASE_COLLECTED|DECREASE_COLLECTED
  paidOn: string; // LocalDate as string YYYY-MM-DD
  method: string; // PaymentMethod: CASH|BANK|CARD|UPI|CHEQUE|OTHER
  externalReference: string | null;
  idempotencyKey: string | null;
  recordedByUserId: number | null;
  recordedByUsername: string | null;
  reversesPaymentId: number | null;
  reason: string | null;
  createdAt: string;
}

export interface PaymentRequest {
  feeAssignmentId: number;
  amountMinorUnits: number; // integer paise (strictly positive)
  paidOn: string; // LocalDate as string YYYY-MM-DD, cannot be future date
  method: string; // PaymentMethod enum value
  externalReference?: string | null;
  idempotencyKey: string; // Required for idempotency
}

export interface PaymentResponse {
  id: number;
  feeAssignmentId: number;
  studentId: number;
  amountMinorUnits: number;
  currency: string;
  paymentType: string;
  direction: string;
  paidOn: string;
  method: string;
  externalReference: string | null;
  idempotencyKey: string | null;
  recordedByUserId: number | null;
  recordedByUsername: string | null;
  reversesPaymentId: number | null;
  reason: string | null;
  createdAt: string;
}

// ---------- Receipt ----------

export interface ReceiptResponse {
  id: number;
  paymentId: number;
  receiptNumber: string;
  issuedAt: string;
  issuedByUserId: number | null;
  pdfPath: string | null;
  snapshot: string | null; // snapshot data (e.g. JSON) or base64
}

// ---------- Fee Summary Reports ----------

export interface FeeSummaryResponse {
  scopeId: number;
  scopeType: string; // 'class' | 'section' | 'student'
  from: string | null; // LocalDate
  to: string | null; // LocalDate
  totalAssignedMinorUnits: number;
  totalCollectedMinorUnits: number;
  totalOutstandingMinorUnits: number;
  pendingCount: number;
  partialCount: number;
  paidCount: number;
  overdueCount: number;
  cancelledCount: number;
  waivedCount: number;
  collectionPercentage: number; // 0-100
}

export interface PendingFeeResponse {
  feeAssignmentId: number;
  studentId: number;
  studentName: string | null;
  admissionNumber: string | null;
  classId: number | null;
  className: string | null;
  sectionId: number | null;
  sectionName: string | null;
  feeStructureName: string | null;
  period: string | null;
  dueDate: string | null; // LocalDate
  assignedAmountMinorUnits: number;
  collectedMinorUnits: number;
  balanceMinorUnits: number;
  currency: string;
}

export interface OverdueFeeResponse {
  feeAssignmentId: number;
  studentId: number;
  studentName: string | null;
  admissionNumber: string | null;
  classId: number | null;
  className: string | null;
  sectionId: number | null;
  sectionName: string | null;
  feeStructureName: string | null;
  period: string | null;
  dueDate: string | null; // LocalDate
  daysOverdue: number;
  assignedAmountMinorUnits: number;
  collectedMinorUnits: number;
  balanceMinorUnits: number;
  currency: string;
}

// ---------- Student Fee Ledger ----------

export interface StudentFeeLedgerResponse {
  feeAssignmentId: number;
  studentId: number;
  studentName: string | null;
  admissionNumber: string | null;
  feeStructureId: number;
  feeStructureName: string | null;
  period: string | null;
  dueDate: string | null; // LocalDate
  assignedAmountMinorUnits: number;
  collectedMinorUnits: number;
  balanceMinorUnits: number;
  currency: string;
  status: string; // FeeAssignmentStatus
  overdue: boolean;
  transactions: PaymentResponse[];
}

// ---------- Collection Report ----------

export interface CollectionReportResponse {
  classId: number | null;
  className: string | null;
  from: string | null; // LocalDate
  to: string | null; // LocalDate
  totalAssignedMinorUnits: number;
  totalCollectedMinorUnits: number;
  totalOutstandingMinorUnits: number;
  transactionCount: number;
  collectionPercentage: number; // 0-100
  students: FeeSummaryResponse[];
}