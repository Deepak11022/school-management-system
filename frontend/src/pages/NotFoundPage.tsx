import { Box, Button, Typography } from '@mui/material';
import { Link } from 'react-router-dom';

export function NotFoundPage() {
  return (
    <Box sx={{ maxWidth: 640, mx: 'auto', mt: 10, px: 2, textAlign: 'center' }}>
      <Typography variant="h4" gutterBottom>
        Page not found
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        The page you are looking for does not exist.
      </Typography>
      <Button component={Link} to="/login" variant="contained">
        Go to sign in
      </Button>
    </Box>
  );
}
