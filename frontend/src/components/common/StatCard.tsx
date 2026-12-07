import { Box, Card, CardContent, Typography } from '@mui/material';
import type { ReactNode } from 'react';
import { alpha } from '@mui/material/styles';

interface StatCardProps {
  label: string;
  value: string | number | undefined;
  icon: ReactNode;
  color: string;
  hint?: string;
  onClick?: () => void;
}

export function StatCard({ label, value, icon, color, hint, onClick }: StatCardProps) {
  return (
    <Card
      onClick={onClick}
      sx={{
        height: '100%',
        cursor: onClick ? 'pointer' : 'default',
        transition: 'transform 0.15s ease, box-shadow 0.15s ease',
        '&:hover': onClick ? { transform: 'translateY(-2px)', boxShadow: '0 10px 24px rgba(15,23,42,0.08)' } : undefined,
      }}
    >
      <CardContent sx={{ p: 2.5, '&:last-child': { pb: 2.5 } }}>
        <Box sx={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 2 }}>
          <Box>
            <Typography sx={{ fontSize: 13, fontWeight: 600, color: 'text.secondary', mb: 0.75 }}>{label}</Typography>
            <Typography sx={{ fontSize: 30, fontWeight: 800, color: '#0f172a', lineHeight: 1.1 }}>{value ?? 0}</Typography>
            {hint && <Typography sx={{ fontSize: 12, color: 'text.secondary', mt: 1 }}>{hint}</Typography>}
          </Box>
          <Box sx={{ width: 48, height: 48, borderRadius: 2.5, bgcolor: alpha(color, 0.1), color, display: 'grid', placeItems: 'center', flexShrink: 0 }}>
            {icon}
          </Box>
        </Box>
      </CardContent>
    </Card>
  );
}
