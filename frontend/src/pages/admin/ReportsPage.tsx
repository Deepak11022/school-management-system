import { Card, CardContent, Typography, Box, Alert } from '@mui/material';
import { BarChart3 } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';

export function ReportsPage() {
  return (
    <Box>
      <PageHeader title="Reports" subtitle="Attendance and school reports." />
      <Card>
        <CardContent sx={{ py: 6, textAlign: 'center' }}>
          <Box sx={{ width: 64, height: 64, borderRadius: 3, bgcolor: '#eff6ff', color: '#2563EB', display: 'grid', placeItems: 'center', mx: 'auto', mb: 2 }}>
            <BarChart3 size={30} />
          </Box>
          <Typography variant="h6" sx={{ mb: 1 }}>Reports module</Typography>
          <Typography color="text.secondary" sx={{ maxWidth: 520, mx: 'auto', mb: 2 }}>
            Attendance summaries are available on the Attendance and Dashboard screens using real backend data.
            Dedicated export (PDF/Excel) and date-range report endpoints are not exposed by the current backend.
          </Typography>
          <Alert severity="info" sx={{ maxWidth: 680, mx: 'auto', textAlign: 'left' }}>
            Available now: per-student and per-section attendance summaries, daily attendance records, and dashboard totals.
            To add exports, implement a backend report/export endpoint (smallest change) and connect it here.
          </Alert>
        </CardContent>
      </Card>
    </Box>
  );
}
