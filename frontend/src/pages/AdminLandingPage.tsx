import { Card, CardContent, Typography } from '@mui/material';
import { useAuth } from '../auth/useAuth';

export function AdminLandingPage() {
  const { user } = useAuth();
  return (
    <Card sx={{ width: '100%', mb: 2 }}>
      <CardContent>
        <Typography variant="h5" sx={{ textAlign: 'center', mb: 2 }}>
          Administration
        </Typography>
        <Typography color="text.secondary" sx={{ textAlign: 'center', mb: 4 }}>
          Welcome, {user?.username}.
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ textAlign: 'center' }}>
          Administration panel management
        </Typography>
      </CardContent>
    </Card>
  );
}