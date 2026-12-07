import { Alert, Box, Typography } from '@mui/material';

interface Props {
  message?: string | null;
  fieldErrors?: Record<string, string>;
}

export function ErrorMessage({ message, fieldErrors }: Props) {
  const entries = Object.entries(fieldErrors ?? {});
  if (!message && entries.length === 0) return null;
  return (
    <Alert severity="error" sx={{ mt: 2 }} role="alert">
      {message && <Typography variant="body2">{message}</Typography>}
      {entries.map(([field, error]) => (
        <Typography key={field} variant="caption" display="block">
          {field}: {error}
        </Typography>
      ))}
    </Alert>
  );
}

export function EmptyState({ title, description }: { title: string; description?: string }) {
  return (
    <Box sx={{ textAlign: 'center', py: 6, color: 'text.secondary' }}>
      <Typography variant="subtitle1">{title}</Typography>
      {description && <Typography variant="body2">{description}</Typography>}
    </Box>
  );
}
