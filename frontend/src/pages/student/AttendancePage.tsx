import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Alert, Box, Button, Card, CardContent, Grid, MenuItem, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material';
import { CalendarDays, Percent, CheckCircle2, XCircle, Clock } from 'lucide-react';
import { attendanceApi } from '../../features/attendance/attendanceApi';
import { type Attendance } from '../../features/attendance/attendanceTypes';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { AttendanceStatusChip } from '../../components/common/AttendanceStatusChip';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';

function dayName(dateStr: string) {
  const d = new Date(dateStr + 'T00:00:00');
  return Number.isNaN(d.getTime()) ? '-' : d.toLocaleDateString(undefined, { weekday: 'short' });
}

export function StudentAttendancePage() {
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');

  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['attendance', 'me', from || undefined, to || undefined],
    queryFn: () => attendanceApi.myAttendance(from || undefined, to || undefined),
  });

  const records: Attendance[] = data?.content ?? [];
  const studentId = records.length > 0 ? records[0].studentId : null;

  const { data: summary, isLoading: summaryLoading, error: summaryError } = useQuery({
    queryKey: ['attendance', 'summary', 'student', studentId, from || undefined, to || undefined],
    queryFn: () => attendanceApi.studentSummary(studentId as number, from || undefined, to || undefined),
    enabled: studentId !== null,
  });

  const filtered = useMemo(() => records.filter((r) => statusFilter === 'ALL' || r.status === statusFilter), [records, statusFilter]);
  const loading = isLoading || summaryLoading;

  return (
    <Box>
      <PageHeader title="My Attendance" subtitle="View your attendance records and summary." action={<Button variant="outlined" onClick={() => void refetch()}>Refresh</Button>} />

      <Card sx={{ mb: 3 }}>
        <CardContent sx={{ pb: '16px !important' }}>
          <Grid container spacing={2}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField label="From date" type="date" value={from} onChange={(e) => setFrom(e.target.value)} size="small" fullWidth InputLabelProps={{ shrink: true }} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField label="To date" type="date" value={to} onChange={(e) => setTo(e.target.value)} size="small" fullWidth InputLabelProps={{ shrink: true }} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField select label="Status" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} size="small" fullWidth>
                <MenuItem value="ALL">All statuses</MenuItem>
                <MenuItem value="PRESENT">Present</MenuItem>
                <MenuItem value="ABSENT">Absent</MenuItem>
                <MenuItem value="LATE">Late</MenuItem>
                <MenuItem value="EXCUSED">Excused</MenuItem>
                <MenuItem value="HALF_DAY">Half Day</MenuItem>
                <MenuItem value="ON_LEAVE">On Leave</MenuItem>
              </TextField>
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <Box sx={{ display: 'flex', alignItems: 'center', height: '100%', color: 'text.secondary', fontSize: 13 }}>
                <CalendarDays size={16} style={{ marginRight: 8 }} /> Showing {filtered.length} record(s)
              </Box>
            </Grid>
          </Grid>
        </CardContent>
      </Card>

      {error ? <Alert severity={(error as any)?.status === 404 ? 'warning' : 'error'} sx={{ mb: 2 }}>{(error as any)?.status === 404 ? 'No student profile is linked to your account yet. Please contact an administrator.' : 'Unable to load your attendance records.'}</Alert> : null}
      {summaryError ? <ErrorMessage message="Unable to load your attendance summary." /> : null}
      {loading ? <FullPageLoader message="Loading your attendance..." /> : null}

      {!loading && !error && (
        <>
          <Grid container spacing={2} sx={{ mb: 3 }}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Attendance %" value={`${(summary?.attendancePercentage ?? 0).toFixed(1)}%`} icon={<Percent size={22} />} color="#172554" /></Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Present" value={summary?.present ?? 0} icon={<CheckCircle2 size={22} />} color="#16A34A" /></Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Absent" value={summary?.absent ?? 0} icon={<XCircle size={22} />} color="#DC2626" /></Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Late" value={summary?.late ?? 0} icon={<Clock size={22} />} color="#F59E0B" /></Grid>
          </Grid>

          <Card>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Attendance history</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Your attendance records (most recent from server).</Typography>
              {filtered.length === 0 ? (
                <Alert severity="info">No attendance records found for the selected filters.</Alert>
              ) : (
                <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell>Date</TableCell>
                        <TableCell>Day</TableCell>
                        <TableCell>Status</TableCell>
                        <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>Subject</TableCell>
                        <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>Remarks</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {filtered.map((record) => (
                        <TableRow key={record.id} hover>
                          <TableCell sx={{ fontWeight: 500 }}>{record.attendanceDate}</TableCell>
                          <TableCell>{dayName(record.attendanceDate)}</TableCell>
                          <TableCell><AttendanceStatusChip status={record.status} /></TableCell>
                          <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>{record.subjectName ?? '-'}</TableCell>
                          <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>{record.remarks ?? '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
              )}
            </CardContent>
          </Card>
        </>
      )}
    </Box>
  );
}

