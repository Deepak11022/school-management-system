import { Chip, type ChipProps } from '@mui/material';
import { ATTENDANCE_STATUS_LABELS, type AttendanceStatusValue } from '../../features/attendance/attendanceTypes';

const STATUS_COLOR: Record<AttendanceStatusValue, ChipProps['color']> = {
  PRESENT: 'success',
  ABSENT: 'error',
  LATE: 'warning',
  EXCUSED: 'info',
  HALF_DAY: 'secondary',
  ON_LEAVE: 'default',
};

export function AttendanceStatusChip({ status }: { status: AttendanceStatusValue }) {
  return <Chip size="small" label={ATTENDANCE_STATUS_LABELS[status]} color={STATUS_COLOR[status]} variant="outlined" />;
}
