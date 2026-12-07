import { useEffect, useMemo, useState } from 'react';
import { useForm, Controller } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Box, Button, Card, CardContent, Dialog, DialogActions, DialogContent, DialogTitle, Grid, IconButton, InputAdornment, MenuItem, Snackbar, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material';
import { Plus, Pencil, Trash2, Search, Layers } from 'lucide-react';
import { classApi } from '../../features/classes/classApi';
import { sectionApi } from '../../features/sections/sectionApi';
import { sectionSchema, type SectionFormValues } from '../../features/sections/sectionSchemas';
import type { Section } from '../../types/api';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';

function SectionDialog({ open, mode, initial, onClose, onSaved }: { open: boolean; mode: 'create' | 'edit'; initial: Section | null; onClose: () => void; onSaved: (msg: string) => void; }) {
  const queryClient = useQueryClient();
  const { data: classes } = useQuery({ queryKey: ['classes'], queryFn: classApi.getAll });
  const [formError, setFormError] = useState<string | null>(null);
  const { control, register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm<SectionFormValues>({ resolver: zodResolver(sectionSchema), defaultValues: { classId: 0, sectionName: '' } });
  useEffect(() => { if (open) { reset({ classId: initial?.classId ?? 0, sectionName: initial?.sectionName ?? '' }); setFormError(null); } }, [open, initial, reset]);
  const { mutateAsync: save, isPending: saving } = useMutation({
    mutationFn: async (values: SectionFormValues) => { const payload = { classId: values.classId, sectionName: values.sectionName.trim() }; return mode === 'create' ? sectionApi.create(payload) : sectionApi.update(initial?.id ?? 0, payload); },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['sections'] }); onSaved(mode === 'create' ? 'Section created.' : 'Section updated.'); onClose(); },
    onError: (error: unknown) => setFormError(error instanceof Error ? error.message : 'Failed to save the section.'),
  });
  const classOptions = (classes ?? []).map((c) => ({ id: c.id, label: c.className }));
  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ fontWeight: 700 }}>{mode === 'create' ? 'Add Section' : 'Edit Section'}</DialogTitle>
      <DialogContent dividers>
        <Box component="form" id="section-form" onSubmit={(event) => void handleSubmit((v) => save(v))(event)} sx={{ pt: 1, display: 'grid', gap: 2 }}>
          {formError ? <ErrorMessage message={formError} /> : null}
          <Controller name="classId" control={control} render={({ field }) => (
            <TextField select label="Class" required fullWidth value={field.value || ''} onChange={(e) => field.onChange(e.target.value === '' ? 0 : Number(e.target.value))} error={Boolean(errors.classId)} helperText={errors.classId?.message}>
              <MenuItem value=""><em>Select a class</em></MenuItem>
              {classOptions.map((o) => <MenuItem key={o.id} value={o.id}>{o.label}</MenuItem>)}
            </TextField>
          )} />
          <TextField label="Section name" required fullWidth {...register('sectionName')} error={Boolean(errors.sectionName)} helperText={errors.sectionName?.message} placeholder="e.g. A" />
        </Box>
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}>
        <Button onClick={onClose} disabled={saving}>Cancel</Button>
        <Button type="submit" form="section-form" variant="contained" disabled={saving || isSubmitting}>{saving || isSubmitting ? 'Saving...' : 'Save'}</Button>
      </DialogActions>
    </Dialog>
  );
}

export function SectionsPage() {
  const queryClient = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<Section | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Section | null>(null);
  const [search, setSearch] = useState('');
  const [classFilter, setClassFilter] = useState<number | ''>('');
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' }>({ open: false, message: '', severity: 'success' });
  const { data, isLoading, error } = useQuery({ queryKey: ['sections'], queryFn: sectionApi.getAll });
  const { data: classes } = useQuery({ queryKey: ['classes'], queryFn: classApi.getAll });
  const { mutateAsync: deleteSection, isPending: deleting } = useMutation({
    mutationFn: async (id: number) => sectionApi.remove(id),
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['sections'] }); setDeleteTarget(null); setSnackbar({ open: true, message: 'Section deleted.', severity: 'success' }); },
    onError: (e: unknown) => setSnackbar({ open: true, message: e instanceof Error ? e.message : 'Failed to delete section. It may be in use.', severity: 'error' }),
  });
  const rows = data ?? [];
  const filtered = useMemo(() => { const q = search.trim().toLowerCase(); return rows.filter((s) => (classFilter === '' || s.classId === classFilter) && (!q || `${s.sectionName} ${s.className ?? ''}`.toLowerCase().includes(q))); }, [rows, search, classFilter]);

  return (
    <Box>
      <PageHeader title="Sections" subtitle="Manage sections within each class." action={<Button variant="contained" startIcon={<Plus size={18} />} onClick={() => setCreateOpen(true)}>Add section</Button>} />
      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 4 }}><StatCard label="Total Sections" value={rows.length} icon={<Layers size={22} />} color="#2563EB" /></Grid>
      </Grid>
      <Card>
        <CardContent>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ mb: 2 }}>
            <TextField placeholder="Search sections..." value={search} onChange={(e) => setSearch(e.target.value)} size="small" fullWidth InputProps={{ startAdornment: <InputAdornment position="start"><Search size={16} /></InputAdornment> }} />
            <TextField select label="Class" size="small" value={classFilter} onChange={(e) => setClassFilter(e.target.value === '' ? '' : Number(e.target.value))} sx={{ minWidth: 180 }}>
              <MenuItem value="">All classes</MenuItem>
              {(classes ?? []).map((c) => <MenuItem key={c.id} value={c.id}>{c.className}</MenuItem>)}
            </TextField>
          </Stack>
          {isLoading ? <FullPageLoader message="Loading sections..." /> : error ? <ErrorMessage message="Unable to load sections." /> : (
            <TableContainer sx={{ border: '1px solid #eef2f7', borderRadius: 2 }}>
              <Table size="small">
                <TableHead><TableRow><TableCell>ID</TableCell><TableCell>Section</TableCell><TableCell>Class</TableCell><TableCell align="right">Actions</TableCell></TableRow></TableHead>
                <TableBody>
                  {filtered.length === 0 ? <TableRow><TableCell colSpan={4}><Typography color="text.secondary" align="center" sx={{ py: 4 }}>{rows.length === 0 ? 'No sections found.' : 'No sections match the current filters.'}</Typography></TableCell></TableRow> : filtered.map((s) => (
                    <TableRow key={s.id} hover>
                      <TableCell>{s.id}</TableCell>
                      <TableCell sx={{ fontWeight: 600 }}>{s.sectionName}</TableCell>
                      <TableCell>{s.className ?? '-'}</TableCell>
                      <TableCell align="right">
                        <IconButton aria-label="edit section" size="small" onClick={() => setEditTarget(s)}><Pencil size={16} /></IconButton>
                        <IconButton aria-label="delete section" size="small" color="error" onClick={() => setDeleteTarget(s)}><Trash2 size={16} /></IconButton>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </CardContent>
      </Card>
      <SectionDialog open={createOpen} mode="create" initial={null} onClose={() => setCreateOpen(false)} onSaved={(m) => setSnackbar({ open: true, message: m, severity: 'success' })} />
      <SectionDialog open={Boolean(editTarget)} mode="edit" initial={editTarget} onClose={() => setEditTarget(null)} onSaved={(m) => setSnackbar({ open: true, message: m, severity: 'success' })} />
      <ConfirmDialog open={Boolean(deleteTarget)} title="Delete section" message={<>Delete section <strong>{deleteTarget?.sectionName}</strong>? This cannot be undone.</>} confirmLabel="Delete" busy={deleting} onCancel={() => setDeleteTarget(null)} onConfirm={() => { if (deleteTarget) void deleteSection(deleteTarget.id).catch(() => undefined); }} />
      <Snackbar open={snackbar.open} autoHideDuration={4000} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}><Alert severity={snackbar.severity} onClose={() => setSnackbar((s) => ({ ...s, open: false }))} variant="filled">{snackbar.message}</Alert></Snackbar>
    </Box>
  );
}
