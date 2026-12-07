import { useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Box, Card, CardContent, Grid, Typography, Button, Stack, Alert, Chip } from '@mui/material';
import { CalendarCheck, Users, BookOpen, Layers, ArrowRight, CheckCircle2 } from 'lucide-react';
import { useAuth } from '../auth/useAuth';
import { teacherApi } from '../features/teachers/teacherApi';
import { attendanceApi } from '../features/attendance/attendanceApi';
import { PageHeader } from '../components/common/PageHeader';
import { StatCard } from '../components/common/StatCard';
import { FullPageLoader } from '../components/common/FullPageLoader';
import { ErrorMessage } from '../components/common/ErrorMessage';

function todayIso() {
  const d = new Date();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${month}-${day}`;
}

export function TeacherLandingPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const dateLabel = new Date().toLocaleDateString(undefined, { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });

  const { data: teacher, isLoading, error } = useQuery({ queryKey: ['teachers', 'me'], queryFn: teacherApi.me });
  const teacherId = teacher?.id ?? null;
  const { data: sections } = useQuery({ queryKey: ['teacher-sections', teacherId], queryFn: () => teacherApi.assignedSections(teacherId as number), enabled: teacherId !== null });

  const sectionList = sections ?? [];
  const firstSectionId = sectionList[0]?.id ?? null;
  const today = todayIso();
  const { data: todaySummary } = useQuery({
    queryKey: ['attendance', 'summary', 'section', firstSectionId, today, today],
    queryFn: () => attendanceApi.sectionSummary(firstSectionId as number, today, today),
    enabled: firstSectionId !== null,
  });

  const assignedClasses = useMemo(() => new Set(sectionList.map((s) => s.className).filter(Boolean)).size, [sectionList]);

  if (isLoading) return <FullPageLoader message="Loading your workspace..." />;
  if (error) return <ErrorMessage message="Unable to load teacher profile." />;

  return (
    <Box>
      <PageHeader
        title="Teacher Dashboard"
        subtitle="Your assigned classes and today's attendance at a glance."
        action={<Button variant="contained" onClick={() => navigate('/teacher/attendance')} endIcon={<ArrowRight size={16} />}>Mark attendance</Button>}
      />

      <Card sx={{ mb: 3 }}>
        <CardContent sx={{ p: { xs: 2.5, md: 3 } }}>
          <Box sx={{ display: 'flex', alignItems: { xs: 'flex-start', md: 'center' }, justifyContent: 'space-between', gap: 2, flexWrap: 'wrap' }}>
            <Box>
              <Typography variant="h5" sx={{ fontWeight: 800, color: '#0f172a' }}>Welcome, {user?.username}</Typography>
              <Typography color="text.secondary" sx={{ mt: 0.5 }}>{dateLabel}</Typography>
              <Stack direction="row" spacing={1} sx={{ mt: 1.25 }}>
                <Chip size="small" label="Teacher" sx={{ bgcolor: '#ecfdf5', color: '#166534' }} />
                {teacher?.employeeId && <Chip size="small" label={`ID: ${teacher.employeeId}`} variant="outlined" />}
              </Stack>
            </Box>
            <Box sx={{ p: 2, bgcolor: '#f8fafc', borderRadius: 2, border: '1px solid #eef2f7', minWidth: 240 }}>
              <Typography sx={{ fontSize: 12, color: 'text.secondary', fontWeight: 600 }}>Today's attendance (first section)</Typography>
              <Typography sx={{ fontSize: 22, fontWeight: 800, color: '#172554', mt: 0.5 }}>
                {todaySummary ? `${todaySummary.attendancePercentage.toFixed(1)}%` : 'Not marked yet'}
              </Typography>
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{firstSectionId ? (sectionList[0]?.sectionName ?? 'Section') : 'No assigned section'}</Typography>
            </Box>
          </Box>
        </CardContent>
      </Card>

      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Assigned Sections" value={sectionList.length} icon={<Layers size={22} />} color="#2563EB" hint="Sections you manage" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Assigned Classes" value={assignedClasses} icon={<BookOpen size={22} />} color="#7c3aed" hint="Distinct classes" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Present Today" value={todaySummary?.present ?? '-'} icon={<CheckCircle2 size={22} />} color="#16A34A" hint="First assigned section" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Total Marked Today" value={todaySummary?.total ?? '-'} icon={<Users size={22} />} color="#0f766e" hint="First assigned section" /></Grid>
      </Grid>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, md: 7 }}>
          <Card>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Assigned sections</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Sections you are authorized to mark attendance for.</Typography>
              {sectionList.length === 0 ? (
                <Alert severity="info">You have no assigned sections yet. Ask the administrator to assign sections to you.</Alert>
              ) : (
                <Stack spacing={1}>
                  {sectionList.map((s) => (
                    <Box key={s.id} sx={{ p: 1.5, border: '1px solid #eef2f7', borderRadius: 2, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 2, flexWrap: 'wrap' }}>
                      <Box>
                        <Typography sx={{ fontWeight: 600, fontSize: 14 }}>{s.sectionName}</Typography>
                        <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{s.className || 'Class'}</Typography>
                      </Box>
                      <Button size="small" variant="outlined" onClick={() => navigate('/teacher/attendance')}>Mark attendance</Button>
                    </Box>
                  ))}
                </Stack>
              )}
            </CardContent>
          </Card>
        </Grid>
        <Grid size={{ xs: 12, md: 5 }}>
          <Card sx={{ height: '100%' }}>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Quick actions</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Common teacher tasks.</Typography>
              <Stack spacing={1.25}>
                <Button variant="outlined" startIcon={<CalendarCheck size={18} />} onClick={() => navigate('/teacher/attendance')} sx={{ justifyContent: 'flex-start' }}>Mark attendance</Button>
                <Button variant="outlined" startIcon={<Users size={18} />} disabled sx={{ justifyContent: 'flex-start' }}>View students (via attendance)</Button>
              </Stack>
              <Alert severity="info" sx={{ mt: 2 }}>You can only view and mark attendance for sections assigned to you. Editing is limited to the last 7 days.</Alert>
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </Box>
  );
}
