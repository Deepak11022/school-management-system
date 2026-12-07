import { useEffect, useMemo, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Alert, Avatar, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle,
  Grid, InputAdornment, MenuItem, Snackbar, Stack, Table, TableBody, TableCell, TableContainer, TableHead,
  TableRow, TextField, ToggleButton, ToggleButtonGroup, Typography,
} from '@mui/material';
import { Search, CheckCircle2, XCircle, Users, Percent, Save } from 'lucide-react';
import { attendanceApi } from '../../features/attendance/attendanceApi';
import { ATTENDANCE_STATUSES, ATTENDANCE_STATUS_LABELS, type AttendanceStatusValue, type Attendance } from '../../features/attendance/attendanceTypes';
import { studentApi } from '../../features/students/studentApi';
import { classApi } from '../../features/classes/classApi';
import { sectionApi } from '../../features/sections/sectionApi';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';
import { AttendanceStatusChip } from '../../components/common/AttendanceStatusChip';

function toIsoDate(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}
function initials(name: string) {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? parts[0]?.[1] ?? '')).toUpperCase() || 'S';
}

export function AdminAttendancePage() {
  const queryClient = useQueryClient();
  const [date, setDate] = useState<string>(toIsoDate(new Date()));
  const [classId, setClassId] = useState<number | null>(null);
  const [sectionId, setSectionId] = useState<number | null>(null);
  const [search, setSearch] = useState('');
  const [bulkStatus, setBulkStatus] = useState<AttendanceStatusValue>('PRESENT');
  const [statusOverrides, setStatusOverrides] = useState<Record<number, AttendanceStatusValue>>({});
  const [confirmBulk, setConfirmBulk] = useState(false);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' | 'info' }>({ open: false, message: '', severity: 'success' });
  // Records/history (existing /api/attendance API)
  const [tab, setTab] = useState<'mark' | 'records'>('mark');
  const [recordStatus, setRecordStatus] = useState<string>('');
  const [recordFrom, setRecordFrom] = useState<string>(toIsoDate(new Date()));
  const [recordTo, setRecordTo] = useState<string>(toIsoDate(new Date()));
  const [recordPage, setRecordPage] = useState(0);
  const recordRows = 10;

  const { data: classes } = useQuery({ queryKey: ['classes'], queryFn: classApi.getAll });
  const { data: sections } = useQuery({ queryKey: ['sections'], queryFn: sectionApi.getAll });
  const classOptions = (classes ?? []).map((c) => ({ id: c.id, label: c.className }));
  const sectionOptions = (sections ?? [])
    .filter((s) => classId === null || s.classId === classId)
    .map((s) => ({ id: s.id, label: s.className ? `${s.sectionName} (${s.className})` : s.sectionName }));

  const { data: roster, isLoading: rosterLoading, error: rosterError } = useQuery({
    queryKey: ['students', 'section', sectionId],
    queryFn: () => studentApi.getAll({ sectionId: sectionId ?? undefined }),
    enabled: sectionId !== null,
  });
  const { data: records, isLoading: recordsLoading, error: recordsError } = useQuery({
    queryKey: ['attendance', 'section', sectionId, date],
    queryFn: () => attendanceApi.bySectionAndDate(sectionId as number, date),
    enabled: sectionId !== null,
  });
  const { data: summary, isLoading: summaryLoading, error: summaryError } = useQuery({
    queryKey: ['attendance', 'summary', 'section', sectionId, date, date],
    queryFn: () => attendanceApi.sectionSummary(sectionId as number, date, date),
    enabled: sectionId !== null,
  });
  const { data: recordPageData, isLoading: recordsListLoading, error: recordsListError } = useQuery({
    queryKey: ['attendance', 'list', sectionId, recordStatus, recordFrom, recordTo, recordPage, recordRows],
    queryFn: () => attendanceApi.list({ sectionId: sectionId ?? undefined, status: recordStatus || undefined, from: recordFrom || undefined, to: recordTo || undefined, page: recordPage, size: recordRows }),
    enabled: tab === 'records',
  });
  const recordItems = recordPageData?.content ?? [];
  const recordTotal = recordPageData?.totalElements ?? 0;
  useEffect(() => { setRecordPage(0); }, [sectionId, recordStatus, recordFrom, recordTo]);

  const recordByStudent = useMemo(() => {
    const m = new Map<number, (typeof records extends (infer T)[] | undefined ? T : never)>();
    (records ?? []).forEach((r) => m.set(r.studentId, r));
    return m;
  }, [records]);

  const filteredRoster = useMemo(() => {
    const q = search.trim().toLowerCase();
    const list = roster ?? [];
    if (!q) return list;
    return list.filter((s) => `${s.firstName} ${s.lastName ?? ''} ${s.admissionNumber}`.toLowerCase().includes(q));
  }, [roster, search]);

  const markAttendance = useMutation({
    mutationFn: async (input: { studentId: number; status: AttendanceStatusValue }) => {
      const existing = recordByStudent.get(input.studentId);
      if (existing) return attendanceApi.patch(existing.id, { status: input.status, remarks: undefined });
      return attendanceApi.create({ studentId: input.studentId, sectionId: sectionId as number, attendanceDate: date, status: input.status });
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['attendance'] }); setSnackbar({ open: true, message: 'Attendance saved.', severity: 'success' }); },
    onError: (e: unknown) => setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to mark attendance.', severity: 'error' }),
  });

  const bulkMark = useMutation({
    mutationFn: async (status: AttendanceStatusValue) => {
      const entries = (roster ?? [])
        .filter((student) => !recordByStudent.has(student.id))
        .map((student) => ({ studentId: student.id, status }));
      if (entries.length === 0) return { sectionId: sectionId as number, attendanceDate: date, total: 0, marked: 0, duplicates: [] as string[], failed: [] as string[] };
      return attendanceApi.createBulk({ sectionId: sectionId as number, attendanceDate: date, defaultStatus: status, entries });
    },
    onSuccess: (result) => {
      void queryClient.invalidateQueries({ queryKey: ['attendance'] });
      setConfirmBulk(false);
      const message = result.total === 0
        ? 'All students already have attendance for this date. You can update individual records below.'
        : result.failed.length > 0
          ? `Marked ${result.marked} of ${result.total} students. ${result.failed.length} failed.`
          : `Marked ${result.marked} students as ${ATTENDANCE_STATUS_LABELS[bulkStatus]}.`;
      setSnackbar({ open: true, message, severity: result.failed.length > 0 ? 'error' : 'success' });
    },
    onError: (e: unknown) => { setConfirmBulk(false); setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to bulk mark attendance.', severity: 'error' }); },
  });

  const effectiveStatus = (studentId: number): AttendanceStatusValue => statusOverrides[studentId] ?? recordByStudent.get(studentId)?.status ?? 'PRESENT';
  const loading = rosterLoading || recordsLoading || summaryLoading;
  const markedCount = (roster ?? []).filter((s) => recordByStudent.has(s.id)).length;

  return (
    <Box>
      <PageHeader
        title="Attendance Management"
        subtitle="Mark daily attendance by class and section. Existing records can be updated individually."
        action={sectionId !== null ? <Chip label={`${markedCount}/${(roster ?? []).length} marked`} color={markedCount === (roster ?? []).length && (roster ?? []).length > 0 ? 'success' : 'default'} variant="outlined" /> : undefined}
      />

      <Stack direction="row" spacing={1} sx={{ mb: 2 }}>
        <Button variant={tab==='mark'?'contained':'outlined'} onClick={() => setTab('mark')}>Mark Attendance</Button>
        <Button variant={tab==='records'?'contained':'outlined'} onClick={() => setTab('records')}>Attendance Records</Button>
      </Stack>

      <Card sx={{ mb: 3 }}>
        <CardContent sx={{ pb: '16px !important' }}>
          <Grid container spacing={2}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField label="Attendance date" type="date" value={date} onChange={(e) => setDate(e.target.value)} size="small" fullWidth InputLabelProps={{ shrink: true }} />
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField select label="Class" value={classId ?? ''} onChange={(e) => { setClassId(e.target.value === '' ? null : Number(e.target.value)); setSectionId(null); }} size="small" fullWidth>
                <MenuItem value="">All classes</MenuItem>
                {classOptions.map((o) => <MenuItem key={o.id} value={o.id}>{o.label}</MenuItem>)}
              </TextField>
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField select label="Section" value={sectionId ?? ''} onChange={(e) => setSectionId(e.target.value === '' ? null : Number(e.target.value))} size="small" fullWidth>
                <MenuItem value="">Select a section</MenuItem>
                {sectionOptions.map((o) => <MenuItem key={o.id} value={o.id}>{o.label}</MenuItem>)}
              </TextField>
            </Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}>
              <TextField label="Search student" value={search} onChange={(e) => setSearch(e.target.value)} size="small" fullWidth placeholder="Name or admission no."
                InputProps={{ startAdornment: <InputAdornment position="start"><Search size={16} /></InputAdornment> }} />
            </Grid>
          </Grid>
        </CardContent>
      </Card>

      {tab === 'records' ? (
        <Card>
          <CardContent>
            <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Attendance records</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Filter and review attendance records using existing attendance APIs.</Typography>
            <Grid container spacing={2} sx={{ mb: 2 }}>
              <Grid size={{ xs: 12, sm: 6, md: 3 }}><TextField label="From" type="date" size="small" fullWidth value={recordFrom} onChange={(e) => setRecordFrom(e.target.value)} InputLabelProps={{ shrink: true }} /></Grid>
              <Grid size={{ xs: 12, sm: 6, md: 3 }}><TextField label="To" type="date" size="small" fullWidth value={recordTo} onChange={(e) => setRecordTo(e.target.value)} InputLabelProps={{ shrink: true }} /></Grid>
              <Grid size={{ xs: 12, sm: 6, md: 3 }}>
                <TextField select label="Status" size="small" fullWidth value={recordStatus} onChange={(e) => setRecordStatus(e.target.value)}>
                  <MenuItem value="">All statuses</MenuItem>
                  {ATTENDANCE_STATUSES.map((s) => <MenuItem key={s} value={s}>{ATTENDANCE_STATUS_LABELS[s]}</MenuItem>)}
                </TextField>
              </Grid>
              <Grid size={{ xs: 12, sm: 6, md: 3 }}><TextField label="Section (uses selector above)" size="small" fullWidth value={sectionOptions.find(o=>o.id===sectionId)?.label ?? 'All sections'} disabled /></Grid>
            </Grid>
            {!sectionId && <Alert severity="info" sx={{ mb: 2 }}>Select a section above to narrow records by class/section. You can also view all records without section filter.</Alert>}
            {recordsListLoading ? <FullPageLoader message="Loading records..." /> : recordsListError ? <ErrorMessage message="Unable to load attendance records." /> : (
              <>
                <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
                  <Table size="small">
                    <TableHead><TableRow><TableCell>Date</TableCell><TableCell>Student</TableCell><TableCell>Status</TableCell><TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>Section</TableCell><TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>Marked by</TableCell></TableRow></TableHead>
                    <TableBody>
                      {recordItems.length === 0 ? <TableRow><TableCell colSpan={5}><Typography align="center" color="text.secondary" sx={{ py: 4 }}>No attendance records found for the selected filters.</Typography></TableCell></TableRow> : recordItems.map((r: Attendance) => (
                        <TableRow key={r.id} hover>
                          <TableCell>{r.attendanceDate}</TableCell>
                          <TableCell>{r.studentName ?? '-'}</TableCell>
                          <TableCell><AttendanceStatusChip status={r.status} /></TableCell>
                          <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>{r.sectionName ?? '-'}</TableCell>
                          <TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>{r.markedByUsername ?? '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mt: 2, gap: 2, flexWrap: 'wrap' }}>
                  <Typography variant="body2" color="text.secondary">Showing {recordItems.length === 0 ? 0 : recordPage * recordRows + 1}-{Math.min((recordPage + 1) * recordRows, recordTotal)} of {recordTotal}</Typography>
                  <Stack direction="row" spacing={1}>
                    <Button size="small" variant="outlined" disabled={recordPage === 0} onClick={() => setRecordPage((p) => p - 1)}>Previous</Button>
                    <Button size="small" variant="outlined" disabled={(recordPage + 1) * recordRows >= recordTotal} onClick={() => setRecordPage((p) => p + 1)}>Next</Button>
                  </Stack>
                </Box>
              </>
            )}
          </CardContent>
        </Card>
      ) : sectionId === null ? (
        <Alert severity="info" sx={{ borderRadius: 2 }}>Select a class and section to load the roster and mark attendance.</Alert>
      ) : loading ? (
        <FullPageLoader message="Loading attendance..." />
      ) : rosterError || recordsError || summaryError ? (
        <ErrorMessage message="Unable to load attendance data. Please check the selected section and try again." />
      ) : (
        <>
          <Grid container spacing={2} sx={{ mb: 3 }}>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Total Students" value={summary?.total ?? (roster ?? []).length} icon={<Users size={22} />} color="#2563EB" /></Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Present" value={summary?.present ?? 0} icon={<CheckCircle2 size={22} />} color="#16A34A" /></Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Absent" value={summary?.absent ?? 0} icon={<XCircle size={22} />} color="#DC2626" /></Grid>
            <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Attendance %" value={`${(summary?.attendancePercentage ?? 0).toFixed(1)}%`} icon={<Percent size={22} />} color="#172554" hint={`Late: ${summary?.late ?? 0}`} /></Grid>
          </Grid>

          <Card sx={{ mb: 3 }}>
            <CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, flexWrap: 'wrap', alignItems: 'center', mb: 2 }}>
                <Box>
                  <Typography variant="h6" sx={{ fontWeight: 700 }}>Mark attendance</Typography>
                  <Typography variant="body2" color="text.secondary">Choose a status per student, or use bulk mark for unmarked students.</Typography>
                </Box>
                <Stack direction="row" spacing={1.5} alignItems="center" flexWrap="wrap">
                  <TextField select size="small" label="Bulk status" value={bulkStatus} onChange={(e) => setBulkStatus(e.target.value as AttendanceStatusValue)} sx={{ minWidth: 160 }}>
                    {ATTENDANCE_STATUSES.map((s) => <MenuItem key={s} value={s}>{ATTENDANCE_STATUS_LABELS[s]}</MenuItem>)}
                  </TextField>
                  <Button variant="contained" color="primary" disabled={bulkMark.isPending || (roster ?? []).length === 0} onClick={() => setConfirmBulk(true)}>
                    Mark all {ATTENDANCE_STATUS_LABELS[bulkStatus].toLowerCase()}
                  </Button>
                </Stack>
              </Box>

              <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      <TableCell>Student</TableCell>
                      <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>Admission No.</TableCell>
                      <TableCell>Status</TableCell>
                      <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>Current</TableCell>
                      <TableCell align="right">Action</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {filteredRoster.length === 0 ? (
                      <TableRow><TableCell colSpan={5}><Typography color="text.secondary" align="center" sx={{ py: 4 }}>{(roster ?? []).length === 0 ? 'No students found for this section.' : 'No students match your search.'}</Typography></TableCell></TableRow>
                    ) : filteredRoster.map((student) => {
                      const name = `${student.firstName}${student.lastName ? ` ${student.lastName}` : ''}`;
                      const current = recordByStudent.get(student.id);
                      const status = effectiveStatus(student.id);
                      return (
                        <TableRow key={student.id} hover>
                          <TableCell>
                            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
                              <Avatar sx={{ width: 34, height: 34, bgcolor: '#e8efff', color: '#1d4ed8', fontSize: 12, fontWeight: 700 }}>{initials(name)}</Avatar>
                              <Box>
                                <Typography sx={{ fontSize: 14, fontWeight: 600 }}>{name}</Typography>
                                <Typography sx={{ fontSize: 12, color: 'text.secondary', display: { md: 'none' } }}>{student.admissionNumber}</Typography>
                              </Box>
                            </Box>
                          </TableCell>
                          <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>{student.admissionNumber}</TableCell>
                          <TableCell>
                            <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap">
                              <ToggleButtonGroup exclusive size="small" value={status} onChange={(_, v) => { if (v) setStatusOverrides((p) => ({ ...p, [student.id]: v })); }}>
                                <ToggleButton value="PRESENT" sx={{ px: 1, py: 0.25, fontSize: 11 }}>P</ToggleButton>
                                <ToggleButton value="ABSENT" sx={{ px: 1, py: 0.25, fontSize: 11 }}>A</ToggleButton>
                                <ToggleButton value="LATE" sx={{ px: 1, py: 0.25, fontSize: 11 }}>L</ToggleButton>
                              </ToggleButtonGroup>
                              <TextField select size="small" value={status} onChange={(e) => setStatusOverrides((p) => ({ ...p, [student.id]: e.target.value as AttendanceStatusValue }))} sx={{ minWidth: 130, '& .MuiInputBase-root': { height: 34 } }}>
                                {ATTENDANCE_STATUSES.map((s) => <MenuItem key={s} value={s}>{ATTENDANCE_STATUS_LABELS[s]}</MenuItem>)}
                              </TextField>
                            </Stack>
                          </TableCell>
                          <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>
                            {current ? <AttendanceStatusChip status={current.status} /> : <Chip size="small" label="Not marked" variant="outlined" />}
                          </TableCell>
                          <TableCell align="right">
                            <Button size="small" variant="contained" startIcon={<Save size={14} />} disabled={markAttendance.isPending}
                              onClick={() => void markAttendance.mutateAsync({ studentId: student.id, status })}>
                              {current ? 'Update' : 'Mark'}
                            </Button>
                          </TableCell>
                        </TableRow>
                      );
                    })}
                  </TableBody>
                </Table>
              </TableContainer>
            </CardContent>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Attendance history (selected date)</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Records already saved for {date}.</Typography>
              {(records ?? []).length === 0 ? (
                <Alert severity="info">No attendance records saved for this date yet.</Alert>
              ) : (
                <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell>Student</TableCell>
                        <TableCell>Status</TableCell>
                        <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>Marked by</TableCell>
                        <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>Updated</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {(records ?? []).map((r) => (
                        <TableRow key={r.id} hover>
                          <TableCell>{r.studentName}</TableCell>
                          <TableCell><AttendanceStatusChip status={r.status} /></TableCell>
                          <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>{r.markedByUsername ?? '-'}</TableCell>
                          <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>{(r.updatedAt ?? r.createdAt) ? new Date((r.updatedAt ?? r.createdAt) as string).toLocaleString() : '-'}</TableCell>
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

      <Dialog open={confirmBulk} onClose={() => setConfirmBulk(false)} maxWidth="xs" fullWidth>
        <DialogTitle sx={{ fontWeight: 700 }}>Confirm bulk attendance</DialogTitle>
        <DialogContent>
          <Typography variant="body2" color="text.secondary">
            This will mark all <strong>unmarked</strong> students in the selected section as <strong>{ATTENDANCE_STATUS_LABELS[bulkStatus]}</strong> for <strong>{date}</strong>. Existing records will not be overwritten.
          </Typography>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setConfirmBulk(false)}>Cancel</Button>
          <Button variant="contained" onClick={() => void bulkMark.mutateAsync(bulkStatus)} disabled={bulkMark.isPending}>
            {bulkMark.isPending ? 'Saving...' : 'Confirm'}
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert>
      </Snackbar>
    </Box>
  );
}













