import type { ReactNode } from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from './useAuth';
import { FullPageLoader } from '../components/common/FullPageLoader';
import { landingPath } from './roles';

interface GuestOnlyProps {
  children?: ReactNode;
}

export function GuestOnly({ children }: GuestOnlyProps) {
  const { status, user } = useAuth();

  if (status === 'loading') return <FullPageLoader message="Checking your session..." />;

  if (status === 'error') return <FullPageLoader message="Checking your session..." />;

  if (status === 'authenticated' && user) {
    const target = landingPath(user.role);
    return <Navigate to={target ?? '/unauthorized'} replace />;
  }

  if (children) return children;
  return <Navigate to="/login" replace />;
}
