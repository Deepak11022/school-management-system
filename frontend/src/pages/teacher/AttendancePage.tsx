import { useMemo, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Alert, Avatar, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle,
  Grid, InputAdornment, MenuItem, Snackbar, Stack, Table, TableBody, TableCell, TableContainer, TableHead,
  TableRow, TextField, ToggleButton, ToggleButtonGroup, Typography,
} from '@mui/material';
import { Search, CheckCircle2, XCircle, Users, Percent, Save } from 'lucide-react';
import { attendanceApi } from '../../features/attendance/attendanceApi';
import { ATTENDANCE_STATUSES, ATTENDANCE_STATUS_LABELS, type AttendanceStatusValue } from '../../features/attendance/attendanceTypes';
import { teacherApi } from '../../features/teachers/teacherApi';
import { studentApi } from '../../features/students/studentApi';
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
const TEACHER_EDIT_WINDOW_DAYS = 7;

export function TeacherAttendancePage() {
  const queryClient = useQueryClient();
  const [date, setDate] = useState<string>(toIsoDate(new Date()));
  const [sectionId, setSectionId] = useState<number | null>(null);
  const [search, setSearch] = useState('');
  const [statusOverrides, setStatusOverrides] = useState<Record<number, AttendanceStatusValue>>({});
  const [confirmBulk, setConfirmBulk] = useState(false);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' | 'info' }>({ open: false, message: '', severity: 'success' });

  const { data: teacher, isLoading: teacherLoading, error: teacherError } = useQuery({ queryKey: ['teachers', 'me'], queryFn: teacherApi.me });
  const teacherId = teacher?.id ?? null;
  const { data: assignedSections } = useQuery({ queryKey: ['teacher-sections', teacherId], queryFn: () => teacherApi.assignedSections(teacherId as number), enabled: teacherId !== null });

  const sectionOptions = assignedSections ?? [];
  const selectedSection = sectionOptions.find((s) => s.id === sectionId) ?? sectionOptions[0] ?? null;
  const effectiveSectionId = selectedSection?.id ?? null;
  const teacherWindowStart = toIsoDate(new Date(Date.now() - TEACHER_EDIT_WINDOW_DAYS * 24 * 60 * 60 * 1000));
  const withinTeacherWindow = date >= teacherWindowStart;
  const canMark = effectiveSectionId !== null && withinTeacherWindow;

  const { data: roster, isLoading: rosterLoading, error: rosterError } = useQuery({
    queryKey: ['students', 'section', effectiveSectionId],
    queryFn: () => studentApi.getAll({ sectionId: effectiveSectionId ?? undefined }),
    enabled: effectiveSectionId !== null,
  });
  const { data: records, isLoading: recordsLoading, error: recordsError } = useQuery({
    queryKey: ['attendance', 'section', effectiveSectionId, date],
    queryFn: () => attendanceApi.bySectionAndDate(effectiveSectionId as number, date),
    enabled: effectiveSectionId !== null,
  });
  const { data: summary } = useQuery({
    queryKey: ['attendance', 'summary', 'section', effectiveSectionId, date, date],
    queryFn: () => attendanceApi.sectionSummary(effectiveSectionId as number, date, date),
    enabled: effectiveSectionId !== null,
  });

  const recordByStudent = useMemo(() => {
    const m = new Map<number, NonNullable<typeof records>[number]>();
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
      return attendanceApi.create({ studentId: input.studentId, sectionId: effectiveSectionId as number, attendanceDate: date, status: input.status });
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['attendance'] }); setSnackbar({ open: true, message: 'Attendance saved.', severity: 'success' }); },
    onError: (e: unknown) => setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to mark attendance.', severity: 'error' }),
  });

  const markBulk = useMutation({
    mutationFn: async () => {
      const entries = (roster ?? []).filter((s) => !recordByStudent.has(s.id)).map((s) => ({ studentId: s.id, status: 'PRESENT' as AttendanceStatusValue }));
      if (entries.length === 0) return { sectionId: effectiveSectionId as number, attendanceDate: date, total: 0, marked: 0, duplicates: [] as string[], failed: [] as string[] };
      return attendanceApi.createBulk({ sectionId: effectiveSectionId as number, attendanceDate: date, defaultStatus: 'PRESENT', entries });
    },
    onSuccess: (result) => {
      void queryClient.invalidateQueries({ queryKey: ['attendance'] }); setConfirmBulk(false);
      const message = result.total === 0 ? 'All students already have attendance for this date.' : `Marked ${result.marked} students present.`;
      setSnackbar({ open: true, message, severity: result.failed.length > 0 ? 'error' : 'success' });
    },
    onError: (e: unknown) => { setConfirmBulk(false); setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to bulk mark.', severity: 'error' }); },
  });

  const effectiveStatus = (studentId: number): AttendanceStatusValue => statusOverrides[studentId] ?? recordByStudent.get(studentId)?.status ?? 'PRESENT';
  const markedCount = (roster ?? []).filter((s) => recordByStudent.has(s.id)).length;

  return (
    <Box>
      <PageHeader title="Mark Attendance" subtitle="Mark attendance for your assigned sections. Editing is limited to the last 7 days."
        action={effectiveSectionId ? <Chip label={`${markedCount}/${(roster ?? []).length} marked`} color={markedCount === (roster ?? []).length && (roster ?? []).length > 0 ? 'success' : 'default'} variant="outlined" /> : undefined} />

      {teacherError ? <ErrorMessage message="Unable to load your teacher profile." /> : null}
      {teacherLoading ? <FullPageLoader message="Loading your profile..." /> : null}

      {!teacherLoading && !teacherError && (
        <>
          {sectionOptions.length === 0 ? <Alert severity="info">You have no assigned sections yet. Ask the administrator to assign sections to you.</Alert> : (
            <Card sx={{ mb: 3 }}>
              <CardContent sx={{ pb: '16px !important' }}>
                <Grid container spacing={2}>
                  <Grid size={{ xs: 12, md: 4 }}>
                    <TextField select label="Assigned section" value={effectiveSectionId ?? ''} onChange={(e) => setSectionId(e.target.value === '' ? null : Number(e.target.value))} size="small" fullWidth>
                      {sectionOptions.map((s) => <MenuItem key={s.id} value={s.id}>{s.className ? `${s.sectionName} (${s.className})` : s.sectionName}</MenuItem>)}
                    </TextField>
                  </Grid>
                  <Grid size={{ xs: 12, md: 4 }}>
                    <TextField label="Attendance date" type="date" value={date} onChange={(e) => setDate(e.target.value)} size="small" fullWidth InputLabelProps={{ shrink: true }} />
                  </Grid>
                  <Grid size={{ xs: 12, md: 4 }}>
                    <TextField label="Search student" value={search} onChange={(e) => setSearch(e.target.value)} size="small" fullWidth placeholder="Name or admission no." InputProps={{ startAdornment: <InputAdornment position="start"><Search size={16} /></InputAdornment> }} />
                  </Grid>
                </Grid>
              </CardContent>
            </Card>
          )}

          {!withinTeacherWindow && effectiveSectionId && (
            <Alert severity="warning" sx={{ mb: 2 }}>This date is outside the teacher editing window (last {TEACHER_EDIT_WINDOW_DAYS} days). You can view but not modify.</Alert>
          )}

          {effectiveSectionId && (
            <>
              <Grid container spacing={2} sx={{ mb: 3 }}>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Total Students" value={summary?.total ?? (roster ?? []).length} icon={<Users size={22} />} color="#2563EB" /></Grid>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Present" value={summary?.present ?? 0} icon={<CheckCircle2 size={22} />} color="#16A34A" /></Grid>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Absent" value={summary?.absent ?? 0} icon={<XCircle size={22} />} color="#DC2626" /></Grid>
                <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Attendance %" value={`${(summary?.attendancePercentage ?? 0).toFixed(1)}%`} icon={<Percent size={22} />} color="#172554" hint={`Late: ${summary?.late ?? 0}`} /></Grid>
              </Grid>

              <Card>
                <CardContent>
                  <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, flexWrap: 'wrap', alignItems: 'center', mb: 2 }}>
                    <Box>
                      <Typography variant="h6" sx={{ fontWeight: 700 }}>Class roster</Typography>
                      <Typography variant="body2" color="text.secondary">Mark or update each student's attendance for {date}.</Typography>
                    </Box>
                    <Button variant="contained" disabled={!canMark || markBulk.isPending || (roster ?? []).length === 0} onClick={() => setConfirmBulk(true)}>Mark all present</Button>
                  </Box>

                  {rosterLoading || recordsLoading ? <FullPageLoader message="Loading attendance..." /> : rosterError || recordsError ? <ErrorMessage message="Unable to load roster/attendance." /> : (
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
                            <TableRow><TableCell colSpan={5}><Typography color="text.secondary" align="center" sx={{ py: 4 }}>{(roster ?? []).length === 0 ? 'No students in this section.' : 'No students match your search.'}</Typography></TableCell></TableRow>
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
                                    <ToggleButtonGroup exclusive size="small" value={status} onChange={(_, v) => { if (v && canMark) setStatusOverrides((p) => ({ ...p, [student.id]: v })); }}>
                                      <ToggleButton value="PRESENT" disabled={!canMark} sx={{ px: 1, py: 0.25, fontSize: 11 }}>P</ToggleButton>
                                      <ToggleButton value="ABSENT" disabled={!canMark} sx={{ px: 1, py: 0.25, fontSize: 11 }}>A</ToggleButton>
                                      <ToggleButton value="LATE" disabled={!canMark} sx={{ px: 1, py: 0.25, fontSize: 11 }}>L</ToggleButton>
                                    </ToggleButtonGroup>
                                    <TextField select size="small" value={status} disabled={!canMark} onChange={(e) => setStatusOverrides((p) => ({ ...p, [student.id]: e.target.value as AttendanceStatusValue }))} sx={{ minWidth: 130, '& .MuiInputBase-root': { height: 34 } }}>
                                      {ATTENDANCE_STATUSES.map((s) => <MenuItem key={s} value={s}>{ATTENDANCE_STATUS_LABELS[s]}</MenuItem>)}
                                    </TextField>
                                  </Stack>
                                </TableCell>
                                <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>{current ? <AttendanceStatusChip status={current.status} /> : <Chip size="small" label="Not marked" variant="outlined" />}</TableCell>
                                <TableCell align="right">
                                  <Button size="small" variant="contained" startIcon={<Save size={14} />} disabled={markAttendance.isPending || !canMark} onClick={() => void markAttendance.mutateAsync({ studentId: student.id, status })}>
                                    {current ? 'Update' : 'Mark'}
                                  </Button>
                                </TableCell>
                              </TableRow>
                            );
                          })}
                        </TableBody>
                      </Table>
                    </TableContainer>
                  )}
                </CardContent>
              </Card>
            </>
          )}
        </>
      )}

      <Dialog open={confirmBulk} onClose={() => setConfirmBulk(false)} maxWidth="xs" fullWidth>
        <DialogTitle sx={{ fontWeight: 700 }}>Confirm mark all present</DialogTitle>
        <DialogContent>
          <Typography variant="body2" color="text.secondary">This will mark all <strong>unmarked</strong> students as <strong>Present</strong> for <strong>{date}</strong>. Existing records will not be overwritten.</Typography>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setConfirmBulk(false)}>Cancel</Button>
          <Button variant="contained" onClick={() => void markBulk.mutateAsync()} disabled={markBulk.isPending}>{markBulk.isPending ? 'Saving...' : 'Confirm'}</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert>
      </Snackbar>
    </Box>
  );
}
