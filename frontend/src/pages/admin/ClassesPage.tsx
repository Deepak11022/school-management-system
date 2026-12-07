import { useEffect, useMemo, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Box, Button, Card, CardContent, Dialog, DialogActions, DialogContent, DialogTitle, Grid, IconButton, InputAdornment, Snackbar, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material';
import { Plus, Pencil, Trash2, Search, BookOpen } from 'lucide-react';
import { classApi } from '../../features/classes/classApi';
import { classSchema, type ClassFormValues } from '../../features/classes/classSchemas';
import type { SchoolClass } from '../../types/api';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';

function ClassDialog({ open, mode, initial, onClose, onSaved }: { open: boolean; mode: 'create' | 'edit'; initial: SchoolClass | null; onClose: () => void; onSaved: (msg: string) => void; }) {
  const queryClient = useQueryClient();
  const [formError, setFormError] = useState<string | null>(null);
  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm<ClassFormValues>({ resolver: zodResolver(classSchema), defaultValues: { className: '' } });
  useEffect(() => { if (open) { reset({ className: initial?.className ?? '' }); setFormError(null); } }, [open, initial, reset]);
  const { mutateAsync: save, isPending: saving } = useMutation({
    mutationFn: async (values: ClassFormValues) => mode === 'create' ? classApi.create({ className: values.className }) : classApi.update(initial?.id ?? 0, { className: values.className }),
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['classes'] }); onSaved(mode === 'create' ? 'Class created.' : 'Class updated.'); onClose(); },
    onError: (error: unknown) => setFormError(error instanceof Error ? error.message : 'Failed to save the class.'),
  });
  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ fontWeight: 700 }}>{mode === 'create' ? 'Add Class' : 'Edit Class'}</DialogTitle>
      <DialogContent dividers>
        <Box component="form" id="class-form" onSubmit={(event) => void handleSubmit((v) => save(v))(event)} sx={{ pt: 1 }}>
          {formError ? <ErrorMessage message={formError} /> : null}
          <TextField label="Class name" required fullWidth {...register('className')} error={Boolean(errors.className)} helperText={errors.className?.message} placeholder="e.g. Grade 6" />
        </Box>
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}>
        <Button onClick={onClose} disabled={saving}>Cancel</Button>
        <Button type="submit" form="class-form" variant="contained" disabled={saving || isSubmitting}>{saving || isSubmitting ? 'Saving...' : 'Save'}</Button>
      </DialogActions>
    </Dialog>
  );
}

export function ClassesPage() {
  const queryClient = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<SchoolClass | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<SchoolClass | null>(null);
  const [search, setSearch] = useState('');
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({ open: false, message: '', severity: 'success' });
  const { data, isLoading, error } = useQuery({ queryKey: ['classes'], queryFn: classApi.getAll });
  const { mutateAsync: deleteClass, isPending: deleting } = useMutation({
    mutationFn: async (id: number) => classApi.remove(id),
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['classes'] }); setDeleteTarget(null); setSnackbar({ open: true, message: 'Class deleted.', severity: 'success' }); },
    onError: (e: unknown) => setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to delete class. It may be in use.', severity: 'error' }),
  });
  const rows = data ?? [];
  const filtered = useMemo(() => { const q = search.trim().toLowerCase(); return q ? rows.filter((c) => c.className.toLowerCase().includes(q)) : rows; }, [rows, search]);

  return (
    <Box>
      <PageHeader title="Classes" subtitle="Manage school classes/grades used to organize sections and students." action={<Button variant="contained" startIcon={<Plus size={18} />} onClick={() => setCreateOpen(true)}>Add class</Button>} />
      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Total Classes" value={rows.length} icon={<BookOpen size={22} />} color="#2563EB" /></Grid>
      </Grid>
      <Card>
        <CardContent>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ mb: 2 }}>
            <TextField placeholder="Search classes..." value={search} onChange={(e) => setSearch(e.target.value)} size="small" fullWidth InputProps={{ startAdornment: <InputAdornment position="start"><Search size={16} /></InputAdornment> }} />
          </Stack>
          {isLoading ? <FullPageLoader message="Loading classes..." /> : error ? <ErrorMessage message="Unable to load the class list." /> : (
            <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
              <Table size="small">
                <TableHead><TableRow><TableCell>ID</TableCell><TableCell>Class name</TableCell><TableCell align="right">Actions</TableCell></TableRow></TableHead>
                <TableBody>
                  {filtered.length === 0 ? <TableRow><TableCell colSpan={3}><Typography color="text.secondary" align="center" sx={{ py: 4 }}>{rows.length === 0 ? 'No classes found.' : 'No classes match your search.'}</Typography></TableCell></TableRow> : filtered.map((c) => (
                    <TableRow key={c.id} hover>
                      <TableCell>{c.id}</TableCell>
                      <TableCell sx={{ fontWeight: 600 }}>{c.className}</TableCell>
                      <TableCell align="right">
                        <IconButton aria-label="edit class" size="small" onClick={() => setEditTarget(c)}><Pencil size={16} /></IconButton>
                        <IconButton aria-label="delete class" size="small" color="error" onClick={() => setDeleteTarget(c)}><Trash2 size={16} /></IconButton>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </CardContent>
      </Card>
      <ClassDialog open={createOpen} mode="create" initial={null} onClose={() => setCreateOpen(false)} onSaved={(m) => setSnackbar({ open: true, message: m, severity: 'success' })} />
      <ClassDialog open={Boolean(editTarget)} mode="edit" initial={editTarget} onClose={() => setEditTarget(null)} onSaved={(m) => setSnackbar({ open: true, message: m, severity: 'success' })} />
      <ConfirmDialog open={Boolean(deleteTarget)} title="Delete class" message={<>Delete class <strong>{deleteTarget?.className}</strong>? This cannot be undone.</>} confirmLabel="Delete" busy={deleting} onCancel={() => setDeleteTarget(null)} onConfirm={() => { if (deleteTarget) void deleteClass(deleteTarget.id).catch(() => undefined); }} />
      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}><Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert></Snackbar>
    </Box>
  );
}
