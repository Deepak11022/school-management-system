import { createBrowserRouter, Navigate } from 'react-router-dom';
import { AdminLayout } from '../components/layout/AdminLayout';
import { AppLayout } from '../components/layout/AppLayout';
import { RequireAuth, RequireRole, GuestOnly } from '../auth';
import { LoginPage } from '../pages/auth/LoginPage';
import { RegisterPage } from '../pages/auth/RegisterPage';
import { UnauthorizedPage } from '../pages/UnauthorizedPage';
import { NotFoundPage } from '../pages/NotFoundPage';
import { TeacherLandingPage } from '../pages/TeacherLandingPage';
import { StudentLandingPage } from '../pages/StudentLandingPage';
import { AdminDashboard } from '../pages/admin/DashboardPage';
import { StudentsPage } from '../pages/admin/StudentsPage';
import { AdminAttendancePage } from '../pages/admin/AttendancePage';
import { TeacherAttendancePage } from '../pages/teacher/AttendancePage';
import { StudentAttendancePage } from '../pages/student/AttendancePage';
import { ReportsPage } from '../pages/admin/ReportsPage';

export const router = createBrowserRouter([
  {
    path: '/login',
    element: (
      <GuestOnly>
        <LoginPage />
      </GuestOnly>
    ),
  },
  {
    path: '/register',
    element: (
      <GuestOnly>
        <RegisterPage />
      </GuestOnly>
    ),
  },
  { path: '/unauthorized', element: <UnauthorizedPage /> },
  {
    path: '/',
    element: <RequireAuth />,
    children: [
      {
        path: 'admin',
        element: <AdminLayout />,
        children: [
          {
            element: (
              <RequireAuth>
                <RequireRole allowed={['ADMIN']} />
              </RequireAuth>
            ),
            children: [
              { index: true, element: <Navigate to="/admin/home" replace /> },
              { path: 'home', element: <AdminDashboard /> },
              { path: 'students', element: <StudentsPage /> },
              { path: 'attendance', element: <AdminAttendancePage /> },
              { path: 'reports', element: <ReportsPage /> },
              // Legacy/hidden routes kept to avoid breaking old links; admin-only still enforced.
              { path: 'teachers', element: <Navigate to="/admin/home" replace /> },
              { path: 'classes', element: <Navigate to="/admin/home" replace /> },
              { path: 'sections', element: <Navigate to="/admin/home" replace /> },
              { path: 'subjects', element: <Navigate to="/admin/home" replace /> },
              { path: 'fees', element: <Navigate to="/admin/home" replace /> },
              { path: 'examinations', element: <Navigate to="/admin/home" replace /> },
            ],
          },
        ],
      },
      {
        path: 'teacher',
        element: <AppLayout />,
        children: [
          { index: true, element: <TeacherLandingPage /> },
          {
            path: 'attendance',
            element: (
              <RequireAuth>
                <RequireRole allowed={['TEACHER']}>
                  <TeacherAttendancePage />
                </RequireRole>
              </RequireAuth>
            ),
          },
        ],
      },
      {
        path: 'student',
        element: <AppLayout />,
        children: [
          { index: true, element: <StudentLandingPage /> },
          {
            path: 'attendance',
            element: (
              <RequireAuth>
                <RequireRole allowed={['STUDENT']}>
                  <StudentAttendancePage />
                </RequireRole>
              </RequireAuth>
            ),
          },
        ],
      },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
]);
