import { Box, Button, Card, CardContent, Typography } from '@mui/material';
import { ShieldX } from 'lucide-react';
import { Link } from 'react-router-dom';

export function UnauthorizedPage() {
  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: '#F8FAFC', p: 2 }}>
      <Card sx={{ maxWidth: 520, width: '100%' }}>
        <CardContent sx={{ p: 4, textAlign: 'center' }}>
          <Box sx={{ width: 64, height: 64, borderRadius: '50%', bgcolor: '#fffbeb', color: '#b45309', display: 'grid', placeItems: 'center', mx: 'auto', mb: 2 }}>
            <ShieldX size={30} />
          </Box>
          <Typography variant="h4" sx={{ fontWeight: 800, color: '#0f172a', mb: 1 }}>Access denied</Typography>
          <Typography color="text.secondary" sx={{ mb: 3, lineHeight: 1.8 }}>
            You do not have permission to view this page. If you believe this is a mistake, contact an administrator.
          </Typography>
          <Button component={Link} to="/login" variant="contained">Back to sign in</Button>
        </CardContent>
      </Card>
    </Box>
  );
}
