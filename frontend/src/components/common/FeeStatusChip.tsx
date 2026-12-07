import { Chip } from '@mui/material';

type FeeStatus = 'PENDING' | 'PARTIAL' | 'PAID' | 'OVERDUE' | 'CANCELLED' | 'WAIVED';

export function FeeStatusChip({ status }: { status: FeeStatus }) {
  const STATUS_LABELS = {
    PENDING: 'Pending',
    PARTIAL: 'Partial',
    PAID: 'Paid',
    OVERDUE: 'Overdue',
    CANCELLED: 'Cancelled',
    WAIVED: 'Waived',
  };
  const STATUS_COLOR = {
    PENDING: 'secondary',
    PARTIAL: 'warning',
    PAID: 'success',
    OVERDUE: 'error',
    CANCELLED: 'action',
    WAIVED: 'info',
  };
  return <Chip size="small" label={STATUS_LABELS[status]} sx={{ color: STATUS_COLOR[status] }} />;
}