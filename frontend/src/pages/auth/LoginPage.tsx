import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, useNavigate } from 'react-router-dom';
import { Box, Button, Card, CardContent, Container, Divider, IconButton, InputAdornment, TextField, Typography, CircularProgress } from '@mui/material';
import { Visibility, VisibilityOff, School } from '@mui/icons-material';
import { useAuth } from '../../auth/useAuth';
import { landingPath } from '../../auth/roles';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { loginSchema, type LoginFormValues } from '../../features/auth/authSchemas';

export function LoginPage() {
  const { status, user, error, login } = useAuth();
  const navigate = useNavigate();
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<LoginFormValues>({ resolver: zodResolver(loginSchema), defaultValues: { username: '', password: '' } });
  const [showPassword, setShowPassword] = useState(false);

  useEffect(() => {
    if (status === 'authenticated' && user) {
      const target = landingPath(user.role);
      if (target) navigate(target, { replace: true });
    }
  }, [status, user, navigate]);

  const onSubmit = async (values: LoginFormValues) => {
    try { await login({ username: values.username, password: values.password }); } catch { /* surfaced by auth context */ }
  };

  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1.1fr 1fr' }, bgcolor: '#F8FAFC' }}>
      <Box sx={{ display: { xs: 'none', md: 'flex' }, flexDirection: 'column', justifyContent: 'space-between', p: 6, background: 'linear-gradient(160deg, #172554 0%, #1e3a8a 55%, #2563EB 100%)', color: 'white' }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
          <Box sx={{ width: 44, height: 44, borderRadius: 2, bgcolor: 'rgba(255,255,255,0.14)', display: 'grid', placeItems: 'center' }}><School /></Box>
          <Box>
            <Typography sx={{ fontWeight: 800, fontSize: 20, lineHeight: 1.1 }}>EduManage</Typography>
            <Typography sx={{ fontSize: 12, color: 'rgba(255,255,255,0.72)' }}>School Management System</Typography>
          </Box>
        </Box>
        <Box sx={{ maxWidth: 460 }}>
          <Typography sx={{ fontSize: 40, fontWeight: 800, lineHeight: 1.15, mb: 2 }}>Manage your school with confidence.</Typography>
          <Typography sx={{ fontSize: 16, color: 'rgba(255,255,255,0.8)', lineHeight: 1.8 }}>A modern workspace for administrators, teachers, and students to handle attendance, records, and day-to-day school operations.</Typography>
        </Box>
        <Typography sx={{ fontSize: 12, color: 'rgba(255,255,255,0.6)' }}>Secure role-based access • Real-time attendance • Student & teacher records</Typography>
      </Box>

      <Container maxWidth="sm" sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', py: 6 }}>
        <Card sx={{ width: '100%', maxWidth: 480, boxShadow: '0 8px 30px rgba(15,23,42,0.06)' }}>
          <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
            <Box sx={{ display: { xs: 'flex', md: 'none' }, alignItems: 'center', gap: 1, mb: 3 }}>
              <Box sx={{ width: 36, height: 36, borderRadius: 1.5, bgcolor: '#172554', color: 'white', display: 'grid', placeItems: 'center' }}><School fontSize="small" /></Box>
              <Typography sx={{ fontWeight: 800, color: '#172554' }}>EduManage</Typography>
            </Box>
            <Typography variant="h4" component="h1" sx={{ fontWeight: 800, color: '#0f172a', mb: 0.75 }}>Welcome back</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>Sign in to your account to continue.</Typography>

            <Box component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
              {error ? <ErrorMessage message={error} /> : null}
              <TextField label="Username or email" autoComplete="username" fullWidth margin="normal" {...register('username')} error={Boolean(errors.username)} helperText={errors.username?.message} />
              <TextField label="Password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" fullWidth margin="normal" {...register('password')} error={Boolean(errors.password)} helperText={errors.password?.message}
                slotProps={{ input: { endAdornment: (<InputAdornment position="end"><IconButton aria-label={showPassword ? 'Hide password' : 'Show password'} onClick={() => setShowPassword((p) => !p)} edge="end" size="small">{showPassword ? <VisibilityOff /> : <Visibility />}</IconButton></InputAdornment>) } }} />
              <Button type="submit" fullWidth variant="contained" disabled={isSubmitting || status === 'loading'} sx={{ mt: 3, py: 1.2 }}>
                {isSubmitting || status === 'loading' ? <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}><CircularProgress size={20} color="inherit" />Signing in...</Box> : 'Sign in'}
              </Button>
            </Box>

            <Divider sx={{ my: 3 }} />
            <Typography variant="body2" align="center" color="text.secondary">
              Don&apos;t have an account? <Link to="/register" style={{ fontWeight: 700, color: '#2563EB', textDecoration: 'none' }}>Create one</Link>
            </Typography>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}
