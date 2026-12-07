import type { ReactNode } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { Alert, Box, Button } from '@mui/material';
import { useAuth } from './useAuth';
import { FullPageLoader } from '../components/common/FullPageLoader';

interface RequireAuthProps {
  children?: ReactNode;
}

export function RequireAuth({ children }: RequireAuthProps) {
  const { status, error, logout } = useAuth();
  const location = useLocation();

  if (status === 'loading') return <FullPageLoader message="Restoring your session..." />;

  if (status === 'error') {
    return (
      <Box sx={{ maxWidth: 640, mx: 'auto', mt: 8, px: 2 }}>
        <Alert
          severity="warning"
          action={
            <Button color="inherit" size="small" onClick={() => window.location.reload()}>
              Retry
            </Button>
          }
        >
          {error || 'Unable to verify your session.'} You are not signed in until verification succeeds.
        </Alert>
        <Button sx={{ mt: 2 }} onClick={() => void logout()}>
          Sign out
        </Button>
      </Box>
    );
  }

  if (status === 'unauthenticated') {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  if (children) return children;
  return <Outlet />;
}
