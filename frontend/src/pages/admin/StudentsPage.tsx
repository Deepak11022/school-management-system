import { useEffect, useMemo, useState } from 'react';
import { useForm, Controller } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Alert, Avatar, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle,
  Grid, IconButton, InputAdornment, MenuItem, Snackbar, Stack, Table, TableBody, TableCell, TableContainer,
  TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import { Plus, Pencil, Trash2, Eye, Search, Users } from 'lucide-react';
import { studentApi } from '../../features/students/studentApi';
import { studentSchema, type StudentFormValues } from '../../features/students/studentSchemas';
import { sectionApi } from '../../features/sections/sectionApi';
import { academicYearApi } from '../../features/academicYears/academicYearApi';
import type { Student, StudentRequest } from '../../types/api';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';

function formatDate(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toISOString().slice(0, 10);
}
function initials(name: string) {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? parts[0]?.[1] ?? '')).toUpperCase() || 'S';
}
function fieldError(err: unknown): string {
  if (err && typeof err === 'object') {
    const e = err as any;
    if (e.fieldErrors && typeof e.fieldErrors === 'object') {
      const msgs = Object.values(e.fieldErrors).filter(Boolean);
      if (msgs.length) return msgs.join(' ');
    }
    if (typeof e.message === 'string' && e.message) return e.message;
  }
  return 'Failed to save the student.';
}

interface StudentFormDialogProps { open: boolean; mode: 'create' | 'edit'; initial?: Student | null; onClose: () => void; }

function StudentFormDialog({ open, mode, initial, onClose }: StudentFormDialogProps) {
  const queryClient = useQueryClient();
  const { data: sections } = useQuery({ queryKey: ['sections'], queryFn: sectionApi.getAll });
  const { data: academicYears } = useQuery({ queryKey: ['academic-years'], queryFn: academicYearApi.getAll });
  const [formError, setFormError] = useState<string | null>(null);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({ open: false, message: '', severity: 'success' });

  const { control, register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm<StudentFormValues>({
    resolver: zodResolver(studentSchema),
    defaultValues: { admissionNumber: '', rollNumber: '', firstName: '', lastName: '', dateOfBirth: '', gender: '', fatherName: '', motherName: '', admissionDate: '', phone: '', email: '', address: '', sectionId: null, academicYearId: undefined as any, guardianName: '', guardianPhone: '', userId: null },
  });

  useEffect(() => {
    if (open) {
      reset({
        admissionNumber: initial?.admissionNumber ?? '', rollNumber: initial?.rollNumber ?? '', firstName: initial?.firstName ?? '', lastName: initial?.lastName ?? '',
        dateOfBirth: initial?.dateOfBirth ?? '', gender: initial?.gender ?? '', fatherName: initial?.fatherName ?? '', motherName: initial?.motherName ?? '',
        admissionDate: initial?.admissionDate ?? '', phone: initial?.phone ?? '', email: initial?.email ?? '', address: initial?.address ?? '',
        sectionId: initial?.sectionId ?? null, academicYearId: (initial?.academicYearId ?? undefined) as any,
        guardianName: initial?.guardianName ?? '', guardianPhone: initial?.guardianPhone ?? '', userId: initial?.userId ?? null,
      });
      setFormError(null);
    }
  }, [open, initial, reset]);

  const { mutateAsync: saveStudent, isPending: saving } = useMutation({
    mutationFn: async (values: StudentFormValues) => {
      const payload: StudentRequest = {
        admissionNumber: values.admissionNumber.trim(), rollNumber: values.rollNumber.trim(), firstName: values.firstName.trim(), lastName: values.lastName?.trim() || null,
        dateOfBirth: values.dateOfBirth || null, gender: values.gender || null, fatherName: values.fatherName.trim(), motherName: values.motherName?.trim() || null,
        admissionDate: values.admissionDate || null, phone: values.phone?.trim() || null, email: values.email?.trim() || null, address: values.address?.trim() || null,
        sectionId: values.sectionId ?? null, academicYearId: values.academicYearId, guardianName: values.guardianName?.trim() || null, guardianPhone: values.guardianPhone?.trim() || null, userId: values.userId ?? null,
      };
      if (mode === 'create') return studentApi.create(payload);
      return studentApi.update(initial?.id ?? 0, payload);
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['students'] }); onClose(); setSnackbar({ open: true, message: mode === 'create' ? 'Student created successfully.' : 'Student updated successfully.', severity: 'success' }); },
    onError: (error: unknown) => { const message = fieldError(error); setFormError(message); setSnackbar({ open: true, message, severity: 'error' }); },
  });

  const onSubmit = async (values: StudentFormValues) => { setFormError(null); try { await saveStudent(values); } catch { /* handled */ } };
  const sectionOptions = useMemo(() => (sections ?? []).map((section) => ({ id: section.id, label: section.className ? `${section.sectionName} (${section.className})` : section.sectionName })), [sections]);
  const yearOptions = useMemo(() => (academicYears ?? []).map((y) => ({ id: y.id, label: y.label })), [academicYears]);

  return (
    <>
      <Dialog open={open} onClose={onClose} maxWidth="md" fullWidth>
        <DialogTitle sx={{ fontWeight: 700 }}>{mode === 'create' ? 'Add Student' : 'Edit Student'}</DialogTitle>
        <DialogContent dividers>
          <Box component="form" id="student-form" onSubmit={(event) => void handleSubmit(onSubmit)(event)}>
            {formError ? <ErrorMessage message={formError} /> : null}
            <Typography sx={{ fontWeight: 700, mb: 1, mt: 0.5 }}>Personal Information</Typography>
            <Grid container spacing={2} sx={{ mb: 1 }}>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Admission number" required fullWidth {...register('admissionNumber')} error={Boolean(errors.admissionNumber)} helperText={errors.admissionNumber?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Roll number" required fullWidth {...register('rollNumber')} error={Boolean(errors.rollNumber)} helperText={errors.rollNumber?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="First name" required fullWidth {...register('firstName')} error={Boolean(errors.firstName)} helperText={errors.firstName?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Last name" fullWidth {...register('lastName')} error={Boolean(errors.lastName)} helperText={errors.lastName?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Date of birth" type="date" fullWidth InputLabelProps={{ shrink: true }} {...register('dateOfBirth')} error={Boolean(errors.dateOfBirth)} helperText={errors.dateOfBirth?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField select label="Gender" fullWidth {...register('gender')} error={Boolean(errors.gender)} helperText={errors.gender?.message || ' '} defaultValue={initial?.gender ?? ''}>
                <MenuItem value="">Not specified</MenuItem><MenuItem value="MALE">Male</MenuItem><MenuItem value="FEMALE">Female</MenuItem><MenuItem value="OTHER">Other</MenuItem>
              </TextField></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Admission date" type="date" fullWidth InputLabelProps={{ shrink: true }} {...register('admissionDate')} error={Boolean(errors.admissionDate)} helperText={errors.admissionDate?.message} /></Grid>
            </Grid>

            <Typography sx={{ fontWeight: 700, mb: 1, mt: 1 }}>Parent Information</Typography>
            <Grid container spacing={2} sx={{ mb: 1 }}>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Father's name" required fullWidth {...register('fatherName')} error={Boolean(errors.fatherName)} helperText={errors.fatherName?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Mother's name" fullWidth {...register('motherName')} error={Boolean(errors.motherName)} helperText={errors.motherName?.message} /></Grid>
            </Grid>

            <Typography sx={{ fontWeight: 700, mb: 1, mt: 1 }}>Academic Information</Typography>
            <Grid container spacing={2} sx={{ mb: 1 }}>
              <Grid size={{ xs: 12, sm: 6 }}>
                <Controller name="academicYearId" control={control} render={({ field }) => (
                  <TextField select label="Academic year" required fullWidth value={field.value ?? ''} onChange={(event) => field.onChange(event.target.value === '' ? undefined : Number(event.target.value))} error={Boolean(errors.academicYearId)} helperText={errors.academicYearId?.message || ' '}>
                    <MenuItem value=""><em>Select academic year</em></MenuItem>
                    {yearOptions.map((option) => <MenuItem key={option.id} value={option.id}>{option.label}</MenuItem>)}
                  </TextField>
                )} />
              </Grid>
              <Grid size={{ xs: 12, sm: 6 }}>
                <Controller name="sectionId" control={control} render={({ field }) => (
                  <TextField select label="Class / Section" fullWidth value={field.value ?? ''} onChange={(event) => field.onChange(event.target.value === '' ? null : Number(event.target.value))}>
                    <MenuItem value=""><em>No section</em></MenuItem>
                    {sectionOptions.map((option) => <MenuItem key={option.id} value={option.id}>{option.label}</MenuItem>)}
                  </TextField>
                )} />
              </Grid>
            </Grid>

            <Typography sx={{ fontWeight: 700, mb: 1, mt: 1 }}>Contact Information</Typography>
            <Grid container spacing={2}>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Email" fullWidth {...register('email')} error={Boolean(errors.email)} helperText={errors.email?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Phone" fullWidth {...register('phone')} error={Boolean(errors.phone)} helperText={errors.phone?.message} /></Grid>
              <Grid size={{ xs: 12 }}><TextField label="Address" fullWidth multiline minRows={2} {...register('address')} error={Boolean(errors.address)} helperText={errors.address?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Guardian name" fullWidth {...register('guardianName')} error={Boolean(errors.guardianName)} helperText={errors.guardianName?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Guardian phone" fullWidth {...register('guardianPhone')} error={Boolean(errors.guardianPhone)} helperText={errors.guardianPhone?.message} /></Grid>
            </Grid>
          </Box>
        </DialogContent>
        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button onClick={onClose} disabled={saving}>Cancel</Button>
          <Button type="submit" form="student-form" variant="contained" disabled={saving || isSubmitting}>{saving || isSubmitting ? 'Saving...' : mode === 'create' ? 'Create student' : 'Save changes'}</Button>
        </DialogActions>
      </Dialog>
      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert>
      </Snackbar>
    </>
  );
}

function StudentViewDialog({ open, student, onClose }: { open: boolean; student: Student | null; onClose: () => void; }) {
  const name = student ? `${student.firstName}${student.lastName ? ` ${student.lastName}` : ''}` : '';
  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle sx={{ fontWeight: 700 }}>Student details</DialogTitle>
      <DialogContent dividers>
        {student && (
          <Box sx={{ display: 'grid', gap: 1.25 }}>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 1 }}>
              <Avatar sx={{ width: 48, height: 48, bgcolor: '#e8efff', color: '#1d4ed8', fontWeight: 700 }}>{initials(name)}</Avatar>
              <Box>
                <Typography sx={{ fontWeight: 700, fontSize: 18 }}>{name}</Typography>
                <Typography variant="body2" color="text.secondary">{student.admissionNumber} {student.rollNumber ? `• Roll ${student.rollNumber}` : ''}</Typography>
              </Box>
            </Box>
            {[['Admission No.', student.admissionNumber], ['Roll No.', student.rollNumber ?? '-'], ["Father's Name", student.fatherName ?? '-'], ["Mother's Name", student.motherName ?? '-'], ['Academic Year', student.academicYearName ?? '-'], ['Section', student.sectionName ?? '-'], ['Gender', student.gender ?? '-'], ['Date of birth', formatDate(student.dateOfBirth)], ['Admission date', formatDate(student.admissionDate)], ['Email', student.email ?? '-'], ['Phone', student.phone ?? '-'], ['Address', student.address ?? '-'], ['Guardian', student.guardianName ?? '-'], ['Guardian phone', student.guardianPhone ?? '-']].map(([k, v]) => (
              <Box key={k} sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, py: 0.5, borderBottom: '1px solid #f1f5f9' }}>
                <Typography variant="body2" color="text.secondary">{k}</Typography><Typography variant="body2" sx={{ fontWeight: 500, textAlign: 'right' }}>{v}</Typography>
              </Box>
            ))}
            <Alert severity="info" sx={{ mt: 1 }}>Attendance history is available from the Attendance screen and the student's own portal. Existing records remain intact; missing new fields are shown as "-".</Alert>
          </Box>
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}><Button onClick={onClose}>Close</Button></DialogActions>
    </Dialog>
  );
}

export function StudentsPage() {
  const queryClient = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<Student | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Student | null>(null);
  const [viewTarget, setViewTarget] = useState<Student | null>(null);
  const [search, setSearch] = useState('');
  const [sectionFilter, setSectionFilter] = useState<number | ''>('');
  const [academicYearFilter, setAcademicYearFilter] = useState<number | ''>('');
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({ open: false, message: '', severity: 'success' });

  const { data, isLoading, error } = useQuery({ queryKey: ['students'], queryFn: () => studentApi.getAll() });
  const { data: sections } = useQuery({ queryKey: ['sections'], queryFn: sectionApi.getAll });
  const { data: academicYears } = useQuery({ queryKey: ['academic-years'], queryFn: academicYearApi.getAll });
  const { mutateAsync: deleteStudent, isPending: deleting } = useMutation({
    mutationFn: async (id: number) => { await studentApi.delete(id); },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['students'] }); setDeleteTarget(null); setSnackbar({ open: true, message: 'Student deleted.', severity: 'success' }); },
    onError: (e: unknown) => setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to delete the student.', severity: 'error' }),
  });

  const students = data ?? [];
  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return students.filter((s) => {
      if (sectionFilter !== '' && s.sectionId !== sectionFilter) return false;
      if (academicYearFilter !== '' && s.academicYearId !== academicYearFilter) return false;
      if (!q) return true;
      return `${s.firstName} ${s.lastName ?? ''} ${s.admissionNumber} ${s.rollNumber ?? ''} ${s.sectionName ?? ''} ${s.fatherName ?? ''} ${s.motherName ?? ''} ${s.email ?? ''} ${s.academicYearName ?? ''}`.toLowerCase().includes(q);
    });
  }, [students, search, sectionFilter, academicYearFilter]);
  const paged = filtered.slice(page * rowsPerPage, page * rowsPerPage + rowsPerPage);
  useEffect(() => { setPage(0); }, [search, sectionFilter, academicYearFilter, rowsPerPage]);

  if (isLoading) return <FullPageLoader message="Loading students..." />;
  if (error) return <ErrorMessage message="Unable to load the student list." />;

  return (
    <Box>
      <PageHeader title="Students" subtitle="Manage student records, enrollment, and profile details." action={<Button variant="contained" startIcon={<Plus size={18} />} onClick={() => setCreateOpen(true)}>Add student</Button>} />

      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Total Students" value={students.length} icon={<Users size={22} />} color="#2563EB" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Assigned to Section" value={students.filter((s) => s.sectionId !== null).length} icon={<Users size={22} />} color="#16A34A" hint="Students with a section" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Unassigned" value={students.filter((s) => s.sectionId === null).length} icon={<Users size={22} />} color="#F59E0B" hint="Need section assignment" /></Grid>
      </Grid>

      <Card>
        <CardContent>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ mb: 2 }}>
            <TextField placeholder="Search by name, admission no., roll no., email..." value={search} onChange={(e) => setSearch(e.target.value)} size="small" fullWidth InputProps={{ startAdornment: <InputAdornment position="start"><Search size={16} /></InputAdornment> }} />
            <TextField select label="Academic year" size="small" value={academicYearFilter} onChange={(e) => setAcademicYearFilter(e.target.value === '' ? '' : Number(e.target.value))} sx={{ minWidth: { md: 180 } }}>
              <MenuItem value="">All years</MenuItem>
              {(academicYears ?? []).map((y) => <MenuItem key={y.id} value={y.id}>{y.label}</MenuItem>)}
            </TextField>
            <TextField select label="Section" size="small" value={sectionFilter} onChange={(e) => setSectionFilter(e.target.value === '' ? '' : Number(e.target.value))} sx={{ minWidth: { md: 220 } }}>
              <MenuItem value="">All sections</MenuItem>
              {(sections ?? []).map((s) => <MenuItem key={s.id} value={s.id}>{s.className ? `${s.sectionName} (${s.className})` : s.sectionName}</MenuItem>)}
            </TextField>
            <TextField select label="Rows" size="small" value={rowsPerPage} onChange={(e) => setRowsPerPage(Number(e.target.value))} sx={{ minWidth: 100 }}>
              {[10, 20, 50].map((n) => <MenuItem key={n} value={n}>{n}</MenuItem>)}
            </TextField>
          </Stack>

          <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Student</TableCell>
                  <TableCell>Admission #</TableCell>
                  <TableCell>Roll #</TableCell>
                  <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>Section</TableCell>
                  <TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>Academic Year</TableCell>
                  <TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>Father</TableCell>
                  <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {paged.length === 0 ? (
                  <TableRow><TableCell colSpan={8}><Typography color="text.secondary" align="center" sx={{ py: 4 }}>{students.length === 0 ? 'No students found. Add your first student.' : 'No students match the current filters.'}</Typography></TableCell></TableRow>
                ) : paged.map((student) => {
                  const name = `${student.firstName}${student.lastName ? ` ${student.lastName}` : ''}`;
                  return (
                    <TableRow key={student.id} hover>
                      <TableCell>
                        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
                          <Avatar sx={{ width: 34, height: 34, bgcolor: '#e8efff', color: '#1d4ed8', fontSize: 12, fontWeight: 700 }}>{initials(name)}</Avatar>
                          <Box>
                            <Typography sx={{ fontSize: 14, fontWeight: 600 }}>{name}</Typography>
                            <Typography sx={{ fontSize: 12, color: 'text.secondary', display: { md: 'none' } }}>{student.sectionName ?? 'No section'}</Typography>
                          </Box>
                        </Box>
                      </TableCell>
                      <TableCell>{student.admissionNumber}</TableCell>
                      <TableCell>{student.rollNumber ?? '-'}</TableCell>
                      <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>{student.sectionName ?? '-'}</TableCell>
                      <TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>{student.academicYearName ?? '-'}</TableCell>
                      <TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>{student.fatherName ?? '-'}</TableCell>
                      <TableCell sx={{ display: { xs: 'none', sm: 'table-cell' } }}><Chip size="small" label={student.sectionId ? 'Assigned' : 'Unassigned'} color={student.sectionId ? 'success' : 'warning'} variant="outlined" /></TableCell>
                      <TableCell align="right">
                        <IconButton aria-label="view student" size="small" onClick={() => setViewTarget(student)}><Eye size={16} /></IconButton>
                        <IconButton aria-label="edit student" size="small" onClick={() => setEditTarget(student)}><Pencil size={16} /></IconButton>
                        <IconButton aria-label="delete student" size="small" color="error" onClick={() => setDeleteTarget(student)}><Trash2 size={16} /></IconButton>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </TableContainer>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mt: 2, gap: 2, flexWrap: 'wrap' }}>
            <Typography variant="body2" color="text.secondary">Showing {paged.length === 0 ? 0 : page * rowsPerPage + 1}-{Math.min((page + 1) * rowsPerPage, filtered.length)} of {filtered.length}</Typography>
            <Stack direction="row" spacing={1}>
              <Button size="small" variant="outlined" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Previous</Button>
              <Button size="small" variant="outlined" disabled={(page + 1) * rowsPerPage >= filtered.length} onClick={() => setPage((p) => p + 1)}>Next</Button>
            </Stack>
          </Box>
        </CardContent>
      </Card>

      <StudentViewDialog open={Boolean(viewTarget)} student={viewTarget} onClose={() => setViewTarget(null)} />
      <StudentFormDialog open={createOpen} mode="create" onClose={() => setCreateOpen(false)} />
      <StudentFormDialog open={Boolean(editTarget)} mode="edit" initial={editTarget} onClose={() => setEditTarget(null)} />
      <ConfirmDialog open={Boolean(deleteTarget)} title="Delete student" message={deleteTarget ? `Delete ${deleteTarget.firstName}${deleteTarget.lastName ? ` ${deleteTarget.lastName}` : ''}? This may fail if attendance history exists (history is preserved).` : ''} confirmLabel={deleting ? 'Deleting...' : 'Delete'} onCancel={() => { if (!deleting) setDeleteTarget(null); }} onConfirm={() => { if (deleteTarget) void deleteStudent(deleteTarget.id); }} busy={deleting} />
      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert>
      </Snackbar>
    </Box>
  );
}
