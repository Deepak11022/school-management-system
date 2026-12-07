import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link } from 'react-router-dom';
import { Box, Button, Card, CardContent, Container, Divider, IconButton, InputAdornment, TextField, Typography } from '@mui/material';
import { Visibility, VisibilityOff, School } from '@mui/icons-material';
import { useAuth } from '../../auth/useAuth';
import { ErrorMessage } from '../../components/common/ErrorMessage';
import { registerSchema, type RegisterFormValues } from '../../features/auth/authSchemas';

export function RegisterPage() {
  const { error, register } = useAuth();
  const { register: registerField, handleSubmit, formState: { errors, isSubmitting } } = useForm<RegisterFormValues>({ resolver: zodResolver(registerSchema), defaultValues: { username: '', email: '', password: '', confirmPassword: '' } });
  const [showPassword, setShowPassword] = useState(false);
  const [registered, setRegistered] = useState(false);

  const onSubmit = async (values: RegisterFormValues) => {
    try { await register({ username: values.username, email: values.email, password: values.password }); setRegistered(true); } catch { /* surfaced by auth context */ }
  };

  if (registered) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: '#F8FAFC', p: 2 }}>
        <Card sx={{ width: '100%', maxWidth: 480, boxShadow: '0 8px 30px rgba(15,23,42,0.06)' }}>
          <CardContent sx={{ p: { xs: 3, sm: 4 }, textAlign: 'center' }}>
            <Box sx={{ width: 56, height: 56, borderRadius: '50%', bgcolor: '#ecfdf5', color: '#16A34A', display: 'grid', placeItems: 'center', mx: 'auto', mb: 2, fontSize: 28 }}>✓</Box>
            <Typography variant="h5" sx={{ fontWeight: 800, mb: 1 }}>Registration successful</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>Your student account has been created. You can now sign in.</Typography>
            <Button component={Link} to="/login" variant="contained" size="large">Go to sign in</Button>
          </CardContent>
        </Card>
      </Box>
    );
  }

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
          <Typography sx={{ fontSize: 40, fontWeight: 800, lineHeight: 1.15, mb: 2 }}>Join your school workspace.</Typography>
          <Typography sx={{ fontSize: 16, color: 'rgba(255,255,255,0.8)', lineHeight: 1.8 }}>Create a student account to access your attendance records and school information.</Typography>
        </Box>
        <Typography sx={{ fontSize: 12, color: 'rgba(255,255,255,0.6)' }}>Your account is secured with role-based access.</Typography>
      </Box>

      <Container maxWidth="sm" sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', py: 6 }}>
        <Card sx={{ width: '100%', maxWidth: 480, boxShadow: '0 8px 30px rgba(15,23,42,0.06)' }}>
          <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
            <Typography variant="h4" component="h1" sx={{ fontWeight: 800, color: '#0f172a', mb: 0.75 }}>Create account</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>Register a student account to get started.</Typography>
            <Box component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
              {error ? <ErrorMessage message={error} /> : null}
              <TextField label="Username" fullWidth margin="normal" autoComplete="username" {...registerField('username')} error={Boolean(errors.username)} helperText={errors.username?.message} />
              <TextField label="Email" type="email" fullWidth margin="normal" autoComplete="email" {...registerField('email')} error={Boolean(errors.email)} helperText={errors.email?.message} />
              <TextField label="Password" type={showPassword ? 'text' : 'password'} fullWidth margin="normal" autoComplete="new-password" {...registerField('password')} error={Boolean(errors.password)} helperText={errors.password?.message}
                slotProps={{ input: { endAdornment: (<InputAdornment position="end"><IconButton aria-label={showPassword ? 'Hide password' : 'Show password'} onClick={() => setShowPassword((p) => !p)} edge="end" size="small">{showPassword ? <VisibilityOff /> : <Visibility />}</IconButton></InputAdornment>) } }} />
              <TextField label="Confirm password" type={showPassword ? 'text' : 'password'} fullWidth margin="normal" autoComplete="new-password" {...registerField('confirmPassword')} error={Boolean(errors.confirmPassword)} helperText={errors.confirmPassword?.message} />
              <Button type="submit" fullWidth variant="contained" disabled={isSubmitting} sx={{ mt: 3, py: 1.2 }}>{isSubmitting ? 'Creating account...' : 'Create account'}</Button>
            </Box>
            <Divider sx={{ my: 3 }} />
            <Typography variant="body2" align="center" color="text.secondary">Already have an account? <Link to="/login" style={{ fontWeight: 700, color: '#2563EB', textDecoration: 'none' }}>Sign in</Link></Typography>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}
