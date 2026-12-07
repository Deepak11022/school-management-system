import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Alert, Box, Button, Card, CardContent, Grid, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material';
import { Users, UserCheck, UserX, Percent, CalendarCheck, UserPlus, ArrowRight } from 'lucide-react';
import { dashboardApi } from '../../features/dashboard/dashboardApi';
import { FullPageLoader } from '../../components/common/FullPageLoader';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { StatCard } from '../../components/common/StatCard';
import { PageHeader } from '../../components/common/PageHeader';

function fmtDate(v?: string | null) {
  if (!v) return '-';
  const d = new Date(v);
  return Number.isNaN(d.getTime()) ? v : d.toLocaleDateString();
}

export function AdminDashboard() {
  const navigate = useNavigate();
  const { data: stats, isLoading, error } = useQuery({ queryKey: ['admin-dashboard-stats'], queryFn: dashboardApi.getAdminStats });

  if (isLoading) return <FullPageLoader message="Loading dashboard..." />;
  if (error || !stats) return <ErrorMessage message="Unable to load your dashboard. Please ensure you are signed in as an admin and the backend is running." />;

  const rate = stats.attendancePercentageToday ?? 0;
  const bars = [
    { label: 'Present', value: stats.presentToday, color: '#16A34A' },
    { label: 'Absent', value: stats.absentToday, color: '#DC2626' },
    { label: 'Late', value: stats.lateToday, color: '#F59E0B' },
  ];
  const max = Math.max(1, ...bars.map((b) => b.value));

  return (
    <Box>
      <PageHeader
        title="Welcome, Admin!"
        subtitle="Here's what's happening in your school today."
        action={<Button variant="contained" startIcon={<UserPlus size={18} />} onClick={() => navigate('/admin/students')}>Add Student</Button>}
      />

      <Grid container spacing={2} sx={{ mb: 3 }}>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Total Students" value={stats.totalStudents} icon={<Users size={22} />} color="#2563EB" hint="Registered students" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Present Today" value={stats.presentToday} icon={<UserCheck size={22} />} color="#16A34A" hint="Marked present" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Absent Today" value={stats.absentToday} icon={<UserX size={22} />} color="#DC2626" hint="Marked absent" /></Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}><StatCard label="Attendance %" value={`${rate.toFixed(1)}%`} icon={<Percent size={22} />} color="#172554" hint="Today's attendance rate" /></Grid>
      </Grid>

      <Grid container spacing={2}>
        <Grid size={{ xs: 12, md: 7 }}>
          <Card sx={{ height: '100%' }}>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Today's Attendance Summary</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>Live attendance counts for today (from attendance records).</Typography>
              <Stack spacing={2.25}>
                {bars.map((b) => (
                  <Box key={b.label}>
                    <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 0.75 }}>
                      <Typography sx={{ fontSize: 13, fontWeight: 600, color: '#334155' }}>{b.label}</Typography>
                      <Typography sx={{ fontSize: 13, fontWeight: 700, color: '#0f172a' }}>{b.value}</Typography>
                    </Box>
                    <Box sx={{ height: 10, bgcolor: '#eef2f7', borderRadius: 999, overflow: 'hidden' }}>
                      <Box sx={{ width: `${(b.value / max) * 100}%`, height: '100%', bgcolor: b.color, borderRadius: 999, transition: 'width .3s ease' }} />
                    </Box>
                  </Box>
                ))}
              </Stack>
              <Box sx={{ mt: 3, p: 2, bgcolor: '#f8fafc', borderRadius: 2, border: '1px solid #eef2f7' }}>
                <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>Marked today: <strong style={{ color: '#0f172a' }}>{(stats.presentToday + stats.absentToday + stats.lateToday)}</strong> students</Typography>
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 5 }}>
          <Card sx={{ height: '100%' }}>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Quick Actions</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Common admin tasks.</Typography>
              <Stack spacing={1.25}>
                <Button variant="outlined" startIcon={<UserPlus size={18} />} onClick={() => navigate('/admin/students')} sx={{ justifyContent: 'flex-start', py: 1.2 }}>Add Student</Button>
                <Button variant="outlined" startIcon={<Users size={18} />} onClick={() => navigate('/admin/students')} sx={{ justifyContent: 'flex-start', py: 1.2 }}>View Students</Button>
                <Button variant="outlined" startIcon={<CalendarCheck size={18} />} onClick={() => navigate('/admin/attendance')} sx={{ justifyContent: 'flex-start', py: 1.2 }}>Mark Attendance</Button>
                <Button variant="outlined" startIcon={<Percent size={18} />} onClick={() => navigate('/admin/attendance')} sx={{ justifyContent: 'flex-start', py: 1.2 }}>View Attendance Records</Button>
              </Stack>
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 7 }}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', mb: 2, gap: 2, flexWrap: 'wrap' }}>
                <Box>
                  <Typography variant="h6" sx={{ fontWeight: 700 }}>Recent Student Registrations</Typography>
                  <Typography variant="body2" color="text.secondary">Latest students added to the system.</Typography>
                </Box>
                <Button size="small" endIcon={<ArrowRight size={14} />} onClick={() => navigate('/admin/students')}>View all</Button>
              </Box>
              {stats.recentStudents.length === 0 ? <Alert severity="info">No recent student registrations.</Alert> : (
                <TableContainer>
                  <Table size="small">
                    <TableHead><TableRow><TableCell>Name</TableCell><TableCell>Admission No.</TableCell><TableCell>Registered</TableCell></TableRow></TableHead>
                    <TableBody>
                      {stats.recentStudents.map((s) => (
                        <TableRow key={s.id} hover>
                          <TableCell sx={{ fontWeight: 500 }}>{s.name}</TableCell>
                          <TableCell>{s.detail}</TableCell>
                          <TableCell>{fmtDate(s.createdAt)}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
              )}
            </CardContent>
          </Card>
        </Grid>

        <Grid size={{ xs: 12, md: 5 }}>
          <Card sx={{ height: '100%' }}>
            <CardContent>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>Recent Attendance Activity</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Based on currently available backend data.</Typography>
              <Stack spacing={1.5}>
                <Box sx={{ p: 1.5, bgcolor: '#f8fafc', borderRadius: 2, border: '1px solid #eef2f7' }}>
                  <Typography sx={{ fontSize: 13, fontWeight: 600 }}>Today's marked records</Typography>
                  <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{(stats.presentToday + stats.absentToday + stats.lateToday)} attendance records recorded today.</Typography>
                </Box>
                <Box sx={{ p: 1.5, bgcolor: '#f8fafc', borderRadius: 2, border: '1px solid #eef2f7' }}>
                  <Typography sx={{ fontSize: 13, fontWeight: 600 }}>Attendance rate</Typography>
                  <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{rate.toFixed(1)}% present/late rate for today's marked records.</Typography>
                </Box>
                <Alert severity="info" sx={{ mt: 1 }}>A detailed "recent attendance activity" feed is not exposed by the backend yet; this panel uses real dashboard summary data.</Alert>
              </Stack>
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </Box>
  );
}

