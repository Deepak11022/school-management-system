import type { ReactNode } from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import type { Role } from '../types/api';
import { useAuth } from './useAuth';

interface RequireRoleProps {
  allowed: Role[];
  children?: ReactNode;
}

export function RequireRole({ allowed, children }: RequireRoleProps) {
  const { user, status } = useAuth();

  if (status !== 'authenticated' || !user) {
    return <Navigate to="/login" replace />;
  }

  if (!allowed.includes(user.role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  if (children) return children;
  return <Outlet />;
}
