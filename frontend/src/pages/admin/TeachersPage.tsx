import { useEffect, useMemo, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Alert, Autocomplete, Avatar, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle,
  Grid, IconButton, InputAdornment, MenuItem, Snackbar, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import { Plus, Pencil, Eye, UserCog, BookOpen, Search, UserCheck } from 'lucide-react';
import { teacherApi } from '../../features/teachers/teacherApi';
import { teacherSchema, type TeacherFormValues } from '../../features/teachers/teacherSchemas';
import { sectionApi } from '../../features/sections/sectionApi';
import { subjectApi } from '../../features/subjects/subjectApi';
import type { Section, Subject, Teacher, TeacherRequest } from '../../types/api';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';

function formatDate(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toISOString().slice(0, 10);
}
function initials(name: string) { const parts = name.trim().split(/\s+/).filter(Boolean); return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? parts[0]?.[1] ?? '')).toUpperCase() || 'T'; }

function TeacherFormDialog({ open, mode, initial, onClose }: { open: boolean; mode: 'create' | 'edit'; initial: Teacher | null; onClose: () => void; }) {
  const queryClient = useQueryClient();
  const [formError, setFormError] = useState<string | null>(null);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({ open: false, message: '', severity: 'success' });
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm<TeacherFormValues>({
    resolver: zodResolver(teacherSchema),
    defaultValues: { employeeId: '', firstName: '', lastName: '', email: '', phone: '', qualification: '', joiningDate: '', username: '', userEmail: '', password: '' },
  });

  useEffect(() => {
    if (open) {
      reset({ employeeId: initial?.employeeId ?? '', firstName: initial?.firstName ?? '', lastName: initial?.lastName ?? '', email: initial?.email ?? '', phone: initial?.phone ?? '', qualification: initial?.qualification ?? '', joiningDate: initial?.joiningDate ?? '', username: '', userEmail: '', password: '' });
      setFormError(null);
    }
  }, [open, initial, reset]);

  const { mutateAsync: saveTeacher, isPending: saving } = useMutation({
    mutationFn: async (values: TeacherFormValues) => {
      const payload: TeacherRequest = { employeeId: values.employeeId.trim(), firstName: values.firstName.trim(), lastName: values.lastName?.trim() || null, email: values.email?.trim() || null, phone: values.phone?.trim() || null, qualification: values.qualification?.trim() || null, joiningDate: values.joiningDate || null, username: values.username?.trim() || null, userEmail: values.userEmail?.trim() || null, password: values.password?.trim() || null };
      if (mode === 'create') return teacherApi.create(payload);
      return teacherApi.update(initial?.id ?? 0, payload);
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['teachers'] }); onClose(); setSnackbar({ open: true, message: mode === 'create' ? 'Teacher created successfully.' : 'Teacher updated successfully.', severity: 'success' }); },
    onError: (error: unknown) => { const message = error instanceof Error ? error.message : 'Failed to save the teacher.'; setFormError(message); setSnackbar({ open: true, message, severity: 'error' }); },
  });

  const onSubmit = async (values: TeacherFormValues) => {
    setFormError(null);
    if (mode === 'create') {
      const missing: Array<'username' | 'userEmail' | 'password'> = [];
      if (!values.username) missing.push('username');
      if (!values.userEmail) missing.push('userEmail');
      if (!values.password) missing.push('password');
      if (missing.length > 0) { missing.forEach((field) => setError(field, { message: 'Required for teacher login.' })); return; }
    }
    try { await saveTeacher(values); } catch { /* handled */ }
  };

  return (
    <>
      <Dialog open={open} onClose={onClose} maxWidth="md" fullWidth>
        <DialogTitle sx={{ fontWeight: 700 }}>{mode === 'create' ? 'Add Teacher' : 'Edit Teacher'}</DialogTitle>
        <DialogContent dividers>
          <Box component="form" id="teacher-form" onSubmit={(event) => void handleSubmit(onSubmit)(event)}>
            {formError ? <ErrorMessage message={formError} /> : null}
            <Grid container spacing={2} sx={{ mt: 0 }}>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Employee ID" required fullWidth {...register('employeeId')} error={Boolean(errors.employeeId)} helperText={errors.employeeId?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="First name" required fullWidth {...register('firstName')} error={Boolean(errors.firstName)} helperText={errors.firstName?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Last name" fullWidth {...register('lastName')} error={Boolean(errors.lastName)} helperText={errors.lastName?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Email" type="email" fullWidth {...register('email')} error={Boolean(errors.email)} helperText={errors.email?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Phone" fullWidth {...register('phone')} error={Boolean(errors.phone)} helperText={errors.phone?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Qualification" fullWidth {...register('qualification')} error={Boolean(errors.qualification)} helperText={errors.qualification?.message} /></Grid>
              <Grid size={{ xs: 12, sm: 6 }}><TextField label="Joining date" type="date" fullWidth InputLabelProps={{ shrink: true }} {...register('joiningDate')} error={Boolean(errors.joiningDate)} helperText={errors.joiningDate?.message} /></Grid>
              {mode === 'create' && (
                <>
                  <Grid size={{ xs: 12 }}><Typography variant="subtitle2" sx={{ mt: 1, color: 'text.secondary' }}>Teacher login account</Typography></Grid>
                  <Grid size={{ xs: 12, sm: 4 }}><TextField label="Username" fullWidth required {...register('username')} error={Boolean(errors.username)} helperText={errors.username?.message} /></Grid>
                  <Grid size={{ xs: 12, sm: 4 }}><TextField label="User email" type="email" fullWidth required {...register('userEmail')} error={Boolean(errors.userEmail)} helperText={errors.userEmail?.message} /></Grid>
                  <Grid size={{ xs: 12, sm: 4 }}><TextField label="Password" type="password" fullWidth required {...register('password')} error={Boolean(errors.password)} helperText={errors.password?.message} /></Grid>
                </>
              )}
            </Grid>
          </Box>
        </DialogContent>
        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button onClick={onClose} disabled={saving}>Cancel</Button>
          <Button type="submit" form="teacher-form" variant="contained" disabled={saving || isSubmitting}>{saving || isSubmitting ? 'Saving...' : mode === 'create' ? 'Create teacher' : 'Save changes'}</Button>
        </DialogActions>
      </Dialog>
      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert>
      </Snackbar>
    </>
  );
}

function AssignSectionsDialog({ open, teacher, onClose }: { open: boolean; teacher: Teacher | null; onClose: () => void; }) {
  const queryClient = useQueryClient();
  const { data: sections } = useQuery({ queryKey: ['sections'], queryFn: sectionApi.getAll });
  const [selected, setSelected] = useState<Section[]>([]);
  const [error, setError] = useState<string | null>(null);
  useEffect(() => { if (open && teacher) setSelected((sections ?? []).filter((section) => teacher.sectionIds.includes(section.id))); }, [open, teacher, sections]);
  const { mutateAsync: assign, isPending: assigning } = useMutation({
    mutationFn: async (sectionIds: number[]) => { if (!teacher) throw new Error('Teacher is required.'); return teacherApi.assignSections(teacher.id, sectionIds); },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['teachers'] }); onClose(); },
    onError: (err: unknown) => setError(err instanceof Error ? err.message : 'Failed to assign sections.'),
  });
  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle sx={{ fontWeight: 700 }}>Assign sections</DialogTitle>
      <DialogContent dividers>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Select sections this teacher can manage and mark attendance for.</Typography>
        {error ? <ErrorMessage message={error} /> : null}
        <Autocomplete multiple options={sections ?? []} getOptionLabel={(option: Section) => option.className ? `${option.sectionName} (${option.className})` : option.sectionName} value={selected} onChange={(_, value: Section[] | null) => setSelected(value ?? [])} renderInput={(params) => <TextField {...params} label="Sections" placeholder="Select sections" />} />
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}>
        <Button onClick={onClose} disabled={assigning}>Cancel</Button>
        <Button onClick={() => void assign(selected.map((s) => s.id))} variant="contained" disabled={assigning}>{assigning ? 'Saving...' : 'Save assignments'}</Button>
      </DialogActions>
    </Dialog>
  );
}

function AssignSubjectsDialog({ open, teacher, onClose }: { open: boolean; teacher: Teacher | null; onClose: () => void; }) {
  const queryClient = useQueryClient();
  const { data: subjects } = useQuery({ queryKey: ['subjects'], queryFn: subjectApi.getAll });
  const [selected, setSelected] = useState<Subject[]>([]);
  const [error, setError] = useState<string | null>(null);
  useEffect(() => { if (open && teacher) setSelected((subjects ?? []).filter((subject) => teacher.subjectIds.includes(subject.id))); }, [open, teacher, subjects]);
  const { mutateAsync: assign, isPending: assigning } = useMutation({
    mutationFn: async (subjectIds: number[]) => { if (!teacher) throw new Error('Teacher is required.'); return teacherApi.assignSubjects(teacher.id, subjectIds); },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['teachers'] }); onClose(); },
    onError: (err: unknown) => setError(err instanceof Error ? err.message : 'Failed to assign subjects.'),
  });
  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle sx={{ fontWeight: 700 }}>Assign subjects</DialogTitle>
      <DialogContent dividers>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Select subjects taught by this teacher.</Typography>
        {error ? <ErrorMessage message={error} /> : null}
        <Autocomplete multiple options={subjects ?? []} getOptionLabel={(option: Subject) => option.subjectCode ? `${option.subjectName} (${option.subjectCode})` : option.subjectName} value={selected} onChange={(_, value: Subject[] | null) => setSelected(value ?? [])} renderInput={(params) => <TextField {...params} label="Subjects" placeholder="Select subjects" />} />
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}>
        <Button onClick={onClose} disabled={assigning}>Cancel</Button>
        <Button onClick={() => void assign(selected.map((s) => s.id))} variant="contained" disabled={assigning}>{assigning ? 'Saving...' : 'Save assignments'}</Button>
      </DialogActions>
    </Dialog>
  );
}

function TeacherViewDialog({ open, teacher, onClose }: { open: boolean; teacher: Teacher | null; onClose: () => void; }) {
  const { data: assignedSections } = useQuery({ queryKey: ['teacher-sections', teacher?.id], queryFn: () => teacherApi.assignedSections(teacher!.id), enabled: Boolean(teacher) });
  const { data: assignedSubjects } = useQuery({ queryKey: ['teacher-subjects', teacher?.id], queryFn: () => teacherApi.assignedSubjects(teacher!.id), enabled: Boolean(teacher) });
  const name = teacher ? `${teacher.firstName}${teacher.lastName ? ` ${teacher.lastName}` : ''}` : '';
  const sectionNames = (assignedSections ?? []).map((s) => s.sectionName).join(', ');
  const subjectLabels = (assignedSubjects ?? []).map((s) => (s.subjectCode ? `${s.subjectName} (${s.subjectCode})` : s.subjectName)).join(', ');
  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle sx={{ fontWeight: 700 }}>Teacher profile</DialogTitle>
      <DialogContent dividers>
        {teacher && (
          <Box sx={{ display: 'grid', gap: 1.25 }}>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 1 }}>
              <Avatar sx={{ width: 48, height: 48, bgcolor: '#ecfdf5', color: '#166534', fontWeight: 700 }}>{initials(name)}</Avatar>
              <Box>
                <Typography sx={{ fontWeight: 700, fontSize: 18 }}>{name}</Typography>
                <Typography variant="body2" color="text.secondary">{teacher.employeeId}</Typography>
              </Box>
              <Chip size="small" label={teacher.active ? 'Active' : 'Inactive'} color={teacher.active ? 'success' : 'default'} variant="outlined" sx={{ ml: 'auto' }} />
            </Box>
            {[['Email', teacher.email ?? '-'], ['Phone', teacher.phone ?? '-'], ['Qualification', teacher.qualification ?? '-'], ['Joining date', formatDate(teacher.joiningDate)], ['Assigned sections', sectionNames || (teacher.sectionIds.length ? `${teacher.sectionIds.length} assigned` : '-')], ['Assigned subjects', subjectLabels || (teacher.subjectIds.length ? `${teacher.subjectIds.length} assigned` : '-')]].map(([k, v]) => (
              <Box key={k} sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, py: 0.5, borderBottom: '1px solid #f1f5f9' }}>
                <Typography variant="body2" color="text.secondary">{k}</Typography><Typography variant="body2" sx={{ fontWeight: 500, textAlign: 'right' }}>{v}</Typography>
              </Box>
            ))}
          </Box>
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}><Button onClick={onClose}>Close</Button></DialogActions>
    </Dialog>
  );
}

export function TeachersPage() {
  const queryClient = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<Teacher | null>(null);
  const [viewTarget, setViewTarget] = useState<Teacher | null>(null);
  const [assignSectionsTarget, setAssignSectionsTarget] = useState<Teacher | null>(null);
  const [assignSubjectsTarget, setAssignSubjectsTarget] = useState<Teacher | null>(null);
  const [toggleTarget, setToggleTarget] = useState<Teacher | null>(null);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({ open: false, message: '', severity: 'success' });

  const { data, isLoading, error } = useQuery({ queryKey: ['teachers'], queryFn: () => teacherApi.getAll() });
  const { mutateAsync: deactivate, isPending: deactivating } = useMutation({ mutationFn: async (id: number) => teacherApi.deactivate(id), onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['teachers'] }) });
  const { mutateAsync: activate, isPending: activating } = useMutation({ mutationFn: async (id: number) => teacherApi.activate(id), onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['teachers'] }) });

  const toggleActive = async (teacher: Teacher) => {
    try {
      if (teacher.active) await deactivate(teacher.id); else await activate(teacher.id);
      setSnackbar({ open: true, message: `Teacher ${teacher.active ? 'deactivated' : 'activated'}.`, severity: 'success' });
      setToggleTarget(null);
    } catch (e) { setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Action failed.', severity: 'error' }); }
  };

  const teachers = data ?? [];
  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return teachers.filter((t) => {
      if (statusFilter === 'ACTIVE' && !t.active) return false;
      if (statusFilter === 'INACTIVE' && t.active) return false;
      if (!q) return true;
      return `${t.firstName} ${t.lastName ?? ''} ${t.employeeId} ${t.email ?? ''} ${t.phone ?? ''}`.toLowerCase().includes(q);
    });
  }, [teachers, search, statusFilter]);
  const paged = filtered.slice(page * rowsPerPage, page * rowsPerPage + rowsPerPage);
  useEffect(() => { setPage(0); }, [search, statusFilter, rowsPerPage]);

  if (isLoading) return <FullPageLoader message="Loading teachers..." />;
  if (error) return <ErrorMessage message="Unable to load the teacher list." />;

  return (
    <Box>
      <PageHeader title="Teachers" subtitle="Manage teacher profiles, assignments, and account status." action={<Button variant="contained" startIcon={<Plus size={18} />} onClick={() => setCreateOpen(true)}>Add teacher</Button>} />

      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Total Teachers" value={teachers.length} icon={<UserCheck size={22} />} color="#2563EB" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Active" value={teachers.filter((t) => t.active).length} icon={<UserCheck size={22} />} color="#16A34A" hint="Can sign in" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Inactive" value={teachers.filter((t) => !t.active).length} icon={<UserCheck size={22} />} color="#64748b" hint="Deactivated accounts" /></Grid>
      </Grid>

      <Card>
        <CardContent>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ mb: 2 }}>
            <TextField placeholder="Search by name, employee ID, email..." value={search} onChange={(e) => setSearch(e.target.value)} size="small" fullWidth InputProps={{ startAdornment: <InputAdornment position="start"><Search size={16} /></InputAdornment> }} />
            <TextField select label="Status" size="small" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} sx={{ minWidth: 160 }}>
              <MenuItem value="ALL">All statuses</MenuItem><MenuItem value="ACTIVE">Active</MenuItem><MenuItem value="INACTIVE">Inactive</MenuItem>
            </TextField>
            <TextField select label="Rows" size="small" value={rowsPerPage} onChange={(e) => setRowsPerPage(Number(e.target.value))} sx={{ minWidth: 100 }}>
              {[10, 20, 50].map((n) => <MenuItem key={n} value={n}>{n}</MenuItem>)}
            </TextField>
          </Stack>

          <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Teacher</TableCell>
                  <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>Employee ID</TableCell>
                  <TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>Contact</TableCell>
                  <TableCell>Assignments</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {paged.length === 0 ? (
                  <TableRow><TableCell colSpan={6}><Typography color="text.secondary" align="center" sx={{ py: 4 }}>{teachers.length === 0 ? 'No teachers found. Add your first teacher.' : 'No teachers match the current filters.'}</Typography></TableCell></TableRow>
                ) : paged.map((teacher) => {
                  const name = `${teacher.firstName}${teacher.lastName ? ` ${teacher.lastName}` : ''}`;
                  return (
                    <TableRow key={teacher.id} hover>
                      <TableCell>
                        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
                          <Avatar sx={{ width: 34, height: 34, bgcolor: '#ecfdf5', color: '#166534', fontSize: 12, fontWeight: 700 }}>{initials(name)}</Avatar>
                          <Box>
                            <Typography sx={{ fontSize: 14, fontWeight: 600 }}>{name}</Typography>
                            <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{teacher.email ?? teacher.employeeId}</Typography>
                          </Box>
                        </Box>
                      </TableCell>
                      <TableCell sx={{ display: { xs: 'none', md: 'table-cell' } }}>{teacher.employeeId}</TableCell>
                      <TableCell sx={{ display: { xs: 'none', lg: 'table-cell' } }}>{teacher.phone ?? '-'}</TableCell>
                      <TableCell>
                        <Stack direction="row" spacing={0.75} flexWrap="wrap">
                          <Chip size="small" label={`${teacher.sectionIds.length} sections`} variant="outlined" />
                          <Chip size="small" label={`${teacher.subjectIds.length} subjects`} variant="outlined" />
                        </Stack>
                      </TableCell>
                      <TableCell><Chip size="small" color={teacher.active ? 'success' : 'default'} variant="outlined" label={teacher.active ? 'Active' : 'Inactive'} /></TableCell>
                      <TableCell align="right">
                        <IconButton aria-label="view teacher" size="small" onClick={() => setViewTarget(teacher)}><Eye size={16} /></IconButton>
                        <IconButton aria-label="edit teacher" size="small" onClick={() => setEditTarget(teacher)}><Pencil size={16} /></IconButton>
                        <IconButton aria-label="assign sections" size="small" onClick={() => setAssignSectionsTarget(teacher)} title="Assign sections"><UserCog size={16} /></IconButton>
                        <IconButton aria-label="assign subjects" size="small" onClick={() => setAssignSubjectsTarget(teacher)} title="Assign subjects"><BookOpen size={16} /></IconButton>
                        <Button size="small" color={teacher.active ? 'warning' : 'success'} onClick={() => setToggleTarget(teacher)}>{teacher.active ? 'Deactivate' : 'Activate'}</Button>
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

      <TeacherViewDialog open={Boolean(viewTarget)} teacher={viewTarget} onClose={() => setViewTarget(null)} />
      <TeacherFormDialog open={createOpen} mode="create" initial={null} onClose={() => setCreateOpen(false)} />
      <TeacherFormDialog open={Boolean(editTarget)} mode="edit" initial={editTarget} onClose={() => setEditTarget(null)} />
      <AssignSectionsDialog open={Boolean(assignSectionsTarget)} teacher={assignSectionsTarget} onClose={() => setAssignSectionsTarget(null)} />
      <AssignSubjectsDialog open={Boolean(assignSubjectsTarget)} teacher={assignSubjectsTarget} onClose={() => setAssignSubjectsTarget(null)} />

      <Dialog open={Boolean(toggleTarget)} onClose={() => setToggleTarget(null)} maxWidth="xs" fullWidth>
        <DialogTitle sx={{ fontWeight: 700 }}>{toggleTarget?.active ? 'Deactivate teacher' : 'Activate teacher'}</DialogTitle>
        <DialogContent>
          <Typography variant="body2" color="text.secondary">{toggleTarget?.active ? `Deactivate ${toggleTarget?.firstName}? They will not be able to sign in.` : `Activate ${toggleTarget?.firstName}?`}</Typography>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setToggleTarget(null)}>Cancel</Button>
          <Button color={toggleTarget?.active ? 'warning' : 'success'} variant="contained" disabled={deactivating || activating} onClick={() => { if (toggleTarget) void toggleActive(toggleTarget); }}>{deactivating || activating ? 'Saving...' : 'Confirm'}</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert>
      </Snackbar>
    </Box>
  );
}
