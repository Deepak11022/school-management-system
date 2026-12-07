import { useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Box, Card, CardContent, Grid, Typography, Button, Stack, Avatar, Chip, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Alert, LinearProgress } from '@mui/material';
import { CalendarCheck, CheckCircle2, XCircle, Clock, User, ArrowRight } from 'lucide-react';
import { useAuth } from '../auth/useAuth';
import { attendanceApi } from '../features/attendance/attendanceApi';
import { AttendanceStatusChip } from '../components/common/AttendanceStatusChip';
import { StatCard } from '../components/common/StatCard';
import { FullPageLoader } from '../components/common/FullPageLoader';
import { PageHeader } from '../components/common/PageHeader';
import type { Attendance } from '../features/attendance/attendanceTypes';

function dayName(dateStr: string) {
  const d = new Date(dateStr + 'T00:00:00');
  return Number.isNaN(d.getTime()) ? '-' : d.toLocaleDateString(undefined, { weekday: 'short' });
}

export function StudentLandingPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const today = new Date();
  const dateLabel = today.toLocaleDateString(undefined, { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });

  const { data, isLoading, error } = useQuery({
    queryKey: ['attendance', 'me', 'dashboard'],
    queryFn: () => attendanceApi.myAttendance(undefined, undefined, 0, 100),
  });

  const records: Attendance[] = data?.content ?? [];
  const studentId = records.length > 0 ? records[0].studentId : null;

  const { data: summary } = useQuery({
    queryKey: ['attendance', 'summary', 'student', studentId, undefined, undefined],
    queryFn: () => attendanceApi.studentSummary(studentId as number),
    enabled: studentId !== null,
  });

  const recent = records.slice(0, 8);

  const monthly = useMemo(() => {
    const map = new Map<string, { month: string; present: number; absent: number; late: number; total: number }>();
    for (const r of records) {
      const d = new Date(r.attendanceDate + 'T00:00:00');
      if (Number.isNaN(d.getTime())) continue;
      const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
      const label = d.toLocaleDateString(undefined, { month: 'short', year: '2-digit' });
      const cur = map.get(key) ?? { month: label, present: 0, absent: 0, late: 0, total: 0 };
      cur.total += 1;
      if (r.status === 'PRESENT') cur.present += 1;
      else if (r.status === 'ABSENT') cur.absent += 1;
      else if (r.status === 'LATE') cur.late += 1;
      else if (r.status === 'HALF_DAY') { cur.present += 0.5; cur.absent += 0.5; }
      map.set(key, cur);
    }
    return Array.from(map.entries()).sort((a, b) => a[0].localeCompare(b[0])).slice(-6).map(([, v]) => v);
  }, [records]);

  if (isLoading) return <FullPageLoader message="Loading your dashboard..." />;
  if (error) {
    const msg = (error as any)?.status === 404
      ? 'No student profile is linked to your account yet. Please contact an administrator to link your student record.'
      : (error as any)?.status === 401
        ? 'Your session has expired. Please sign in again.'
        : 'Unable to load your dashboard. Please try again, or contact an administrator if your student profile is not linked.';
    return (
      <Box>
        <PageHeader title="Student Dashboard" subtitle="Your attendance overview and recent activity." />
        <Alert severity={(error as any)?.status === 404 ? 'warning' : 'error'} sx={{ mb: 2 }}>{msg}</Alert>
      </Box>
    );
  }

  const initials = (user?.username || 'S').slice(0, 2).toUpperCase();
  const pct = summary?.attendancePercentage ?? 0;

  return (
    <Box>
      <PageHeader
        title="Student Dashboard"
        subtitle="Your attendance overview and recent activity."
        action={<Button variant="contained" onClick={() => navigate('/student/attendance')} endIcon={<ArrowRight size={16} />}>View attendance</Button>}
      />

      <Card sx={{ mb: 3, overflow: 'hidden' }}>
        <CardContent sx={{ p: { xs: 2.5, md: 3 } }}>
          <Box sx={{ display: 'flex', alignItems: { xs: 'flex-start', md: 'center' }, justifyContent: 'space-between', gap: 2, flexWrap: 'wrap' }}>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 2 }}>
              <Avatar sx={{ width: 64, height: 64, bgcolor: '#172554', fontSize: 22, fontWeight: 800 }}>{initials}</Avatar>
              <Box>
                <Typography variant="h5" sx={{ fontWeight: 800, color: '#0f172a' }}>Welcome back, {user?.username}</Typography>
                <Typography color="text.secondary" sx={{ mt: 0.5 }}>{dateLabel}</Typography>
                <Stack direction="row" spacing={1} sx={{ mt: 1.25 }} flexWrap="wrap">
                  <Chip size="small" label="Student" sx={{ bgcolor: '#eff6ff', color: '#1d4ed8' }} />
                  {records[0]?.studentName && <Chip size="small" icon={<User size={14} />} label={records[0].studentName} variant="outlined" />}
                </Stack>
              </Box>
            </Box>
            <Box sx={{ minWidth: 220 }}>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 0.75 }}>
                <Typography sx={{ fontSize: 13, fontWeight: 600, color: 'text.secondary' }}>Overall attendance</Typography>
                <Typography sx={{ fontSize: 13, fontWeight: 800, color: '#172554' }}>{pct.toFixed(1)}%</Typography>
              </Box>
              <LinearProgress variant="determinate" value={Math.max(0, Math.min(100, pct))} sx={{ height: 10, borderRadius: 999, bgcolor: '#e2e8f0', '& .MuiLinearProgress-bar': { bgcolor: pct >= 75 ? '#16A34A' : pct >= 50 ? '#F59E0B' : '#DC2626', borderRadius: 999 } }} />
              <Typography sx={{ fontSize: 12, color: 'text.secondary', mt: 0.75 }}>Based on your recorded attendance.</Typography>
            </Box>
          </Box>
        </CardContent>
      </Card>

      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard label="Attendance %" value={`${pct.toFixed(1)}%`} icon={<CalendarCheck size={22} />} color="#2563EB" hint="Overall rate" />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard label="Present Days" value={summary?.present ?? 0} icon={<CheckCircle2 size={22} />} color="#16A34A" hint="Days marked present" />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard label="Absent Days" value={summary?.absent ?? 0} icon={<XCircle size={22} />} color="#DC2626" hint="Days marked absent" />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <StatCard label="Late Days" value={summary?.late ?? 0} icon={<Clock size={22} />} color="#F59E0B" hint="Days marked late" />
        </Grid>
      </Grid>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, lg: 7 }}>
          <Card sx={{ height: '100%' }}>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Attendance overview</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Last 6 months (from your records).</Typography>
              {monthly.length === 0 ? (
                <Alert severity="info">No attendance data to chart yet.</Alert>
              ) : (
                <Box sx={{ display: 'flex', alignItems: 'flex-end', gap: 2, height: 220, pt: 1 }}>
                  {monthly.map((m) => {
                    const max = Math.max(1, ...monthly.map((x) => x.total));
                    const pH = (m.present / max) * 160;
                    const aH = (m.absent / max) * 160;
                    const lH = (m.late / max) * 160;
                    return (
                      <Box key={m.month} sx={{ flex: 1, textAlign: 'center' }}>
                        <Box sx={{ height: 170, display: 'flex', alignItems: 'flex-end', justifyContent: 'center', gap: 0.5 }}>
                          <Box title={`Present: ${m.present}`} sx={{ width: 14, height: Math.max(4, pH), bgcolor: '#16A34A', borderRadius: 1 }} />
                          <Box title={`Absent: ${m.absent}`} sx={{ width: 14, height: Math.max(4, aH), bgcolor: '#DC2626', borderRadius: 1 }} />
                          <Box title={`Late: ${m.late}`} sx={{ width: 14, height: Math.max(4, lH), bgcolor: '#F59E0B', borderRadius: 1 }} />
                        </Box>
                        <Typography sx={{ fontSize: 11, color: 'text.secondary', mt: 1, fontWeight: 600 }}>{m.month}</Typography>
                      </Box>
                    );
                  })}
                </Box>
              )}
              <Stack direction="row" spacing={2} sx={{ mt: 2 }} flexWrap="wrap">
                {[['Present', '#16A34A'], ['Absent', '#DC2626'], ['Late', '#F59E0B']].map(([l, c]) => (
                  <Box key={l} sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
                    <Box sx={{ width: 10, height: 10, borderRadius: 0.5, bgcolor: c }} />
                    <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{l}</Typography>
                  </Box>
                ))}
              </Stack>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, lg: 5 }}>
          <Card sx={{ height: '100%' }}>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Quick actions</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Common student tasks.</Typography>
              <Stack spacing={1.5}>
                <Button variant="outlined" onClick={() => navigate('/student/attendance')} startIcon={<CalendarCheck size={18} />} sx={{ justifyContent: 'flex-start', py: 1.25 }}>View my attendance</Button>
                <Button variant="outlined" disabled startIcon={<User size={18} />} sx={{ justifyContent: 'flex-start', py: 1.25 }}>My profile (coming soon)</Button>
              </Stack>
              <Box sx={{ mt: 3, p: 2, bgcolor: '#f8fafc', borderRadius: 2, border: '1px solid #eef2f7' }}>
                <Typography sx={{ fontSize: 13, fontWeight: 700, color: '#0f172a', mb: 0.5 }}>Attendance tip</Typography>
                <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>Keep your attendance above 75% to stay in good standing. Contact your teacher if you see an incorrect record.</Typography>
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12 }}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2, mb: 2, flexWrap: 'wrap' }}>
                <Box>
                  <Typography variant="h6" sx={{ fontWeight: 700 }}>Recent attendance</Typography>
                  <Typography variant="body2" color="text.secondary">Your latest attendance records.</Typography>
                </Box>
                <Button size="small" onClick={() => navigate('/student/attendance')} endIcon={<ArrowRight size={14} />}>See all</Button>
              </Box>
              {recent.length === 0 ? (
                <Alert severity="info">No attendance records found yet.</Alert>
              ) : (
                <TableContainer>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell>Date</TableCell>
                        <TableCell>Day</TableCell>
                        <TableCell>Status</TableCell>
                        <TableCell>Subject</TableCell>
                        <TableCell>Marked by</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {recent.map((r) => (
                        <TableRow key={r.id} hover>
                          <TableCell sx={{ fontWeight: 500 }}>{r.attendanceDate}</TableCell>
                          <TableCell>{dayName(r.attendanceDate)}</TableCell>
                          <TableCell><AttendanceStatusChip status={r.status} /></TableCell>
                          <TableCell>{r.subjectName ?? '-'}</TableCell>
                          <TableCell>{r.markedByUsername ?? '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
              )}
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </Box>
  );
}



