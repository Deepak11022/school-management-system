import { alpha, createTheme } from '@mui/material/styles';

const navy = '#172554';
const blue = '#2563EB';

export const theme = createTheme({
  palette: {
    primary: { main: navy, dark: '#0f1a3d', light: '#2a3f7a', contrastText: '#fff' },
    secondary: { main: blue, dark: '#1d4ed8', light: '#60a5fa', contrastText: '#fff' },
    background: { default: '#F8FAFC', paper: '#FFFFFF' },
    text: { primary: '#0f172a', secondary: '#64748b' },
    success: { main: '#16A34A' },
    warning: { main: '#F59E0B' },
    error: { main: '#DC2626' },
    divider: '#e2e8f0',
  },
  shape: { borderRadius: 12 },
  typography: {
    fontFamily: '"Inter", "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif',
    h4: { fontWeight: 700, letterSpacing: '-0.02em' },
    h5: { fontWeight: 700, letterSpacing: '-0.01em' },
    h6: { fontWeight: 700 },
    subtitle1: { fontWeight: 600 },
    subtitle2: { fontWeight: 600 },
    button: { textTransform: 'none', fontWeight: 600 },
    body2: { lineHeight: 1.6 },
  },
  components: {
    MuiCssBaseline: {
      styleOverrides: {
        body: { margin: 0, minWidth: 320, backgroundColor: '#F8FAFC' },
        '*::-webkit-scrollbar': { width: 8, height: 8 },
        '*::-webkit-scrollbar-thumb': { backgroundColor: '#cbd5e1', borderRadius: 8 },
      },
    },
    MuiPaper: {
      defaultProps: { elevation: 0 },
      styleOverrides: {
        root: {
          backgroundImage: 'none',
          border: '1px solid #e8edf3',
          boxShadow: '0 1px 2px rgba(15, 23, 42, 0.04), 0 6px 16px rgba(15, 23, 42, 0.03)',
        },
      },
    },
    MuiCard: {
      defaultProps: { elevation: 0 },
      styleOverrides: {
        root: {
          borderRadius: 16,
          border: '1px solid #e8edf3',
          boxShadow: '0 1px 2px rgba(15, 23, 42, 0.04), 0 6px 16px rgba(15, 23, 42, 0.03)',
        },
      },
    },
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: {
        root: { borderRadius: 10, paddingInline: 18, paddingBlock: 8 },
        containedPrimary: { '&:hover': { backgroundColor: '#1e3a6d' } },
      },
    },
    MuiTextField: {
      defaultProps: { fullWidth: true, margin: 'normal', size: 'small' },
    },
    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          backgroundColor: '#fff',
          borderRadius: 10,
          '& .MuiOutlinedInput-notchedOutline': { borderColor: '#dbe3ee' },
          '&:hover .MuiOutlinedInput-notchedOutline': { borderColor: '#93a8c7' },
        },
      },
    },
    MuiChip: {
      styleOverrides: { root: { fontWeight: 600, borderRadius: 8 } },
    },
    MuiTableCell: {
      styleOverrides: {
        head: { fontWeight: 700, color: '#334155', backgroundColor: '#f8fafc', borderBottomColor: '#e2e8f0' },
        root: { borderBottomColor: '#edf2f7' },
      },
    },
    MuiTableRow: {
      styleOverrides: {
        root: { '&:hover': { backgroundColor: '#f8fbff' } },
      },
    },
    MuiListItemButton: {
      styleOverrides: {
        root: {
          borderRadius: 10,
          marginInline: 8,
          marginBlock: 2,
          '&.Mui-selected': {
            backgroundColor: alpha(blue, 0.1),
            color: navy,
            '& .MuiListItemIcon-root': { color: blue },
            '&:hover': { backgroundColor: alpha(blue, 0.14) },
          },
        },
      },
    },
    MuiListItemIcon: {
      styleOverrides: { root: { minWidth: 40, color: '#64748b' } },
    },
    MuiDrawer: {
      styleOverrides: { paper: { borderRight: '1px solid #e8edf3', borderRadius: 0 } },
    },
    MuiAppBar: {
      styleOverrides: { root: { backgroundColor: '#ffffff', color: '#0f172a' } },
    },
    MuiAlert: {
      styleOverrides: { root: { borderRadius: 10 } },
    },
    MuiDialog: {
      styleOverrides: { paper: { borderRadius: 16 } },
    },
  },
});
