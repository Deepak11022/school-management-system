import { useEffect, useMemo, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Box, Button, Card, CardContent, Dialog, DialogActions, DialogContent, DialogTitle, Grid, IconButton, InputAdornment, Snackbar, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material';
import { Plus, Pencil, Trash2, Search, BookMarked } from 'lucide-react';
import { subjectApi } from '../../features/subjects/subjectApi';
import { subjectSchema, type SubjectFormValues } from '../../features/subjects/subjectSchemas';
import type { Subject } from '../../types/api';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';

function SubjectDialog({ open, mode, initial, onClose, onSaved }: { open: boolean; mode: 'create' | 'edit'; initial: Subject | null; onClose: () => void; onSaved: (msg: string) => void; }) {
  const queryClient = useQueryClient();
  const [formError, setFormError] = useState<string | null>(null);
  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm<SubjectFormValues>({ resolver: zodResolver(subjectSchema), defaultValues: { subjectName: '', subjectCode: '' } });
  useEffect(() => { if (open) { reset({ subjectName: initial?.subjectName ?? '', subjectCode: initial?.subjectCode ?? '' }); setFormError(null); } }, [open, initial, reset]);
  const { mutateAsync: save, isPending: saving } = useMutation({
    mutationFn: async (values: SubjectFormValues) => { const payload = { subjectName: values.subjectName.trim(), subjectCode: values.subjectCode?.trim() || null }; return mode === 'create' ? subjectApi.create(payload) : subjectApi.update(initial?.id ?? 0, payload); },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['subjects'] }); onSaved(mode === 'create' ? 'Subject created.' : 'Subject updated.'); onClose(); },
    onError: (error: unknown) => setFormError(error instanceof Error ? error.message : 'Failed to save the subject.'),
  });
  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ fontWeight: 700 }}>{mode === 'create' ? 'Add Subject' : 'Edit Subject'}</DialogTitle>
      <DialogContent dividers>
        <Box component="form" id="subject-form" onSubmit={(event) => void handleSubmit((v) => save(v))(event)} sx={{ pt: 1, display: 'grid', gap: 2 }}>
          {formError ? <ErrorMessage message={formError} /> : null}
          <TextField label="Subject name" required fullWidth {...register('subjectName')} error={Boolean(errors.subjectName)} helperText={errors.subjectName?.message} placeholder="e.g. Mathematics" />
          <TextField label="Subject code" fullWidth {...register('subjectCode')} error={Boolean(errors.subjectCode)} helperText={errors.subjectCode?.message} placeholder="e.g. MATH-101" />
        </Box>
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}>
        <Button onClick={onClose} disabled={saving}>Cancel</Button>
        <Button type="submit" form="subject-form" variant="contained" disabled={saving || isSubmitting}>{saving || isSubmitting ? 'Saving...' : 'Save'}</Button>
      </DialogActions>
    </Dialog>
  );
}

export function SubjectsPage() {
  const queryClient = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<Subject | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Subject | null>(null);
  const [search, setSearch] = useState('');
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({ open: false, message: '', severity: 'success' });
  const { data, isLoading, error } = useQuery({ queryKey: ['subjects'], queryFn: subjectApi.getAll });
  const { mutateAsync: deleteSubject, isPending: deleting } = useMutation({
    mutationFn: async (id: number) => subjectApi.remove(id),
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['subjects'] }); setDeleteTarget(null); setSnackbar({ open: true, message: 'Subject deleted.', severity: 'success' }); },
    onError: (e: unknown) => setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to delete subject. It may be in use.', severity: 'error' }),
  });
  const rows = data ?? [];
  const filtered = useMemo(() => { const q = search.trim().toLowerCase(); return q ? rows.filter((s) => `${s.subjectName} ${s.subjectCode ?? ''}`.toLowerCase().includes(q)) : rows; }, [rows, search]);

  return (
    <Box>
      <PageHeader title="Subjects" subtitle="Manage subjects taught at the school." action={<Button variant="contained" startIcon={<Plus size={18} />} onClick={() => setCreateOpen(true)}>Add subject</Button>} />
      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Total Subjects" value={rows.length} icon={<BookMarked size={22} />} color="#2563EB" /></Grid>
      </Grid>
      <Card>
        <CardContent>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ mb: 2 }}>
            <TextField placeholder="Search subjects..." value={search} onChange={(e) => setSearch(e.target.value)} size="small" fullWidth InputProps={{ startAdornment: <InputAdornment position="start"><Search size={16} /></InputAdornment> }} />
          </Stack>
          {isLoading ? <FullPageLoader message="Loading subjects..." /> : error ? <ErrorMessage message="Unable to load subjects." /> : (
            <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
              <Table size="small">
                <TableHead><TableRow><TableCell>ID</TableCell><TableCell>Subject name</TableCell><TableCell>Code</TableCell><TableCell align="right">Actions</TableCell></TableRow></TableHead>
                <TableBody>
                  {filtered.length === 0 ? <TableRow><TableCell colSpan={4}><Typography color="text.secondary" align="center" sx={{ py: 4 }}>{rows.length === 0 ? 'No subjects found.' : 'No subjects match your search.'}</Typography></TableCell></TableRow> : filtered.map((s) => (
                    <TableRow key={s.id} hover>
                      <TableCell>{s.id}</TableCell>
                      <TableCell sx={{ fontWeight: 600 }}>{s.subjectName}</TableCell>
                      <TableCell>{s.subjectCode ?? '-'}</TableCell>
                      <TableCell align="right">
                        <IconButton aria-label="edit subject" size="small" onClick={() => setEditTarget(s)}><Pencil size={16} /></IconButton>
                        <IconButton aria-label="delete subject" size="small" color="error" onClick={() => setDeleteTarget(s)}><Trash2 size={16} /></IconButton>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </CardContent>
      </Card>
      <SubjectDialog open={createOpen} mode="create" initial={null} onClose={() => setCreateOpen(false)} onSaved={(m) => setSnackbar({ open: true, message: m, severity: 'success' })} />
      <SubjectDialog open={Boolean(editTarget)} mode="edit" initial={editTarget} onClose={() => setEditTarget(null)} onSaved={(m) => setSnackbar({ open: true, message: m, severity: 'success' })} />
      <ConfirmDialog open={Boolean(deleteTarget)} title="Delete subject" message={<>Delete subject <strong>{deleteTarget?.subjectName}</strong>? This cannot be undone.</>} confirmLabel="Delete" busy={deleting} onCancel={() => setDeleteTarget(null)} onConfirm={() => { if (deleteTarget) void deleteSubject(deleteTarget.id).catch(() => undefined); }} />
      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}><Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert></Snackbar>
    </Box>
  );
}
