import type { Role } from '../types/api';

export const SUPPORTED_ROLES: Role[] = ['ADMIN', 'TEACHER', 'STUDENT'];

/** PARENT intentionally has no frontend landing page. */
export function landingPath(role: Role | undefined): string | null {
  if (role === 'ADMIN') return '/admin/home';
  if (role === 'TEACHER') return '/teacher';
  if (role === 'STUDENT') return '/student';
  return null;
}
