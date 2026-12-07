import { useMemo, useState, type ReactNode } from 'react';
import { Outlet, Link as RouterLink, useLocation, useNavigate } from 'react-router-dom';
import {
  AppBar, Avatar, Box, Breadcrumbs, Chip, Divider, Drawer, IconButton, Link, List, ListItem,
  ListItemButton, ListItemIcon, ListItemText, Menu, MenuItem, Toolbar, Tooltip, Typography, useMediaQuery,
} from '@mui/material';
import { useTheme, alpha } from '@mui/material/styles';
import {
  LayoutDashboard, Users, CalendarCheck,
  LogOut, Menu as MenuIcon, ChevronLeft, ChevronRight, Bell,
} from 'lucide-react';
import { useAuth } from '../../auth/useAuth';

const DRAWER_WIDTH = 272;
const DRAWER_COLLAPSED = 84;

export interface NavItem {
  label: string;
  path: string;
  icon: ReactNode;
  roles?: Array<'ADMIN' | 'TEACHER' | 'STUDENT'>;
}

const NAV_ITEMS: NavItem[] = [
  { label: 'Home', path: '/admin/home', icon: <LayoutDashboard size={20} />, roles: ['ADMIN'] },
  { label: 'Students', path: '/admin/students', icon: <Users size={20} />, roles: ['ADMIN'] },
  { label: 'Attendance', path: '/admin/attendance', icon: <CalendarCheck size={20} />, roles: ['ADMIN'] },

  { label: 'Dashboard', path: '/teacher', icon: <LayoutDashboard size={20} />, roles: ['TEACHER'] },
  { label: 'Attendance', path: '/teacher/attendance', icon: <CalendarCheck size={20} />, roles: ['TEACHER'] },

  { label: 'Dashboard', path: '/student', icon: <LayoutDashboard size={20} />, roles: ['STUDENT'] },
  { label: 'My Attendance', path: '/student/attendance', icon: <CalendarCheck size={20} />, roles: ['STUDENT'] },
];

function titleForPath(pathname: string): string {
  const map: Record<string, string> = {
    '/admin': 'Home', '/admin/home': 'Home', '/admin/students': 'Students', '/admin/attendance': 'Attendance', '/admin/reports': 'Reports',
    '/teacher': 'Dashboard', '/teacher/attendance': 'Attendance',
    '/student': 'Dashboard', '/student/attendance': 'My Attendance',
  };
  if (map[pathname]) return map[pathname];
  const entry = Object.entries(map).find(([k]) => !['/admin','/admin/home','/teacher','/student'].includes(k) && pathname.startsWith(k));
  return entry?.[1] ?? 'Home';
}

function roleHome(role?: string) {
  if (role === 'ADMIN') return '/admin/home';
  if (role === 'TEACHER') return '/teacher';
  return '/student';
}

export function DashboardLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const theme = useTheme();
  const isMobile = useMediaQuery(theme.breakpoints.down('md'));
  const [mobileOpen, setMobileOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(false);
  const [anchor, setAnchor] = useState<HTMLElement | null>(null);

  const role = (user?.role as 'ADMIN' | 'TEACHER' | 'STUDENT' | undefined) ?? 'STUDENT';
  const items = NAV_ITEMS.filter((i) => !i.roles || i.roles.includes(role));

  const activePath = useMemo(() => {
    const p = location.pathname;
    const exact = items.find((i) => i.path === p);
    if (exact) return exact.path;
    const pref = items.filter((i) => i.path !== roleHome(role) && p.startsWith(i.path + '/')).sort((a,b)=>b.path.length-a.path.length)[0];
    if (pref) return pref.path;
    return items.find((i) => i.path === roleHome(role))?.path ?? p;
  }, [location.pathname, items, role]);

  const pageTitle = titleForPath(location.pathname);
  const home = roleHome(role);
  const crumbs = useMemo(() => {
    const parts = location.pathname.split('/').filter(Boolean);
    const acc: { label: string; path: string }[] = [];
    let cur = '';
    for (const part of parts) {
      cur += '/' + part;
      const label = titleForPath(cur);
      acc.push({ label: label === 'Dashboard' && cur !== home ? part : label, path: cur });
    }
    // normalize root
    if (acc.length === 0) acc.push({ label: 'Dashboard', path: home });
    return acc;
  }, [location.pathname, home]);

  const drawerW = collapsed && !isMobile ? DRAWER_COLLAPSED : DRAWER_WIDTH;
  const initials = (user?.username || 'U').slice(0, 2).toUpperCase();

  const sidebar = (
    <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column', bgcolor: '#0f1a3d', color: '#e2e8f0' }}>
      <Toolbar sx={{ px: 2.5, minHeight: 72, display: 'flex', alignItems: 'center', justifyContent: collapsed && !isMobile ? 'center' : 'space-between', gap: 1 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, overflow: 'hidden' }}>
          <Box sx={{ width: 40, height: 40, borderRadius: 2, bgcolor: '#2563EB', display: 'grid', placeItems: 'center', color: '#fff', fontWeight: 800, flexShrink: 0 }}>
            S
          </Box>
          {(!collapsed || isMobile) && (
            <Box>
              <Typography sx={{ fontWeight: 800, color: '#fff', lineHeight: 1.1, fontSize: 15 }}>School Management</Typography>
              <Typography sx={{ fontSize: 11, color: '#94a3b8', letterSpacing: 0.3 }}>Management System</Typography>
            </Box>
          )}
        </Box>
        {!isMobile && (
          <IconButton size="small" onClick={() => setCollapsed((v) => !v)} sx={{ color: '#94a3b8', '&:hover': { color: '#fff', bgcolor: 'rgba(255,255,255,0.08)' } }}>
            {collapsed ? <ChevronRight size={18} /> : <ChevronLeft size={18} />}
          </IconButton>
        )}
      </Toolbar>
      <Divider sx={{ borderColor: 'rgba(255,255,255,0.08)' }} />
      <Box sx={{ px: collapsed && !isMobile ? 1 : 2, py: 2 }}>
        {(!collapsed || isMobile) && <Typography sx={{ px: 1.5, mb: 1, fontSize: 11, fontWeight: 700, letterSpacing: 1, color: '#64748b', textTransform: 'uppercase' }}>Menu</Typography>}
        <List disablePadding>
          {items.map((item) => {
            const active = activePath === item.path;
            const btn = (
              <ListItemButton
                key={item.path}
                selected={active}
                onClick={() => { navigate(item.path); if (isMobile) setMobileOpen(false); }}
                sx={{
                  minHeight: 46,
                  justifyContent: collapsed && !isMobile ? 'center' : 'flex-start',
                  px: 1.5,
                  color: active ? '#fff' : '#cbd5e1',
                  '& .MuiListItemIcon-root': { color: active ? '#60a5fa' : '#94a3b8', minWidth: collapsed && !isMobile ? 0 : 40 },
                  '&.Mui-selected': { bgcolor: 'rgba(37,99,235,0.22)', '&:hover': { bgcolor: 'rgba(37,99,235,0.30)' } },
                  '&:hover': { bgcolor: 'rgba(255,255,255,0.06)' },
                }}
              >
                <ListItemIcon>{item.icon}</ListItemIcon>
                {(!collapsed || isMobile) && <ListItemText primary={item.label} primaryTypographyProps={{ fontSize: 14, fontWeight: active ? 700 : 500 }} />}
              </ListItemButton>
            );
            return (
              <ListItem key={item.path} disablePadding sx={{ display: 'block', mb: 0.5 }}>
                {collapsed && !isMobile ? <Tooltip title={item.label} placement="right">{btn}</Tooltip> : btn}
              </ListItem>
            );
          })}
        </List>
      </Box>
      <Box sx={{ mt: 'auto', p: 2 }}>
        <Divider sx={{ borderColor: 'rgba(255,255,255,0.08)', mb: 2 }} />
        {(!collapsed || isMobile) ? (
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, px: 1 }}>
            <Avatar sx={{ width: 36, height: 36, bgcolor: '#2563EB', fontSize: 14, fontWeight: 700 }}>{initials}</Avatar>
            <Box sx={{ minWidth: 0 }}>
              <Typography sx={{ fontSize: 13, fontWeight: 600, color: '#f1f5f9' }} noWrap>{user?.username}</Typography>
              <Typography sx={{ fontSize: 11, color: '#94a3b8' }}>{role}</Typography>
            </Box>
          </Box>
        ) : (
          <Box sx={{ display: 'flex', justifyContent: 'center' }}>
            <Avatar sx={{ width: 36, height: 36, bgcolor: '#2563EB', fontSize: 14, fontWeight: 700 }}>{initials}</Avatar>
          </Box>
        )}
      </Box>
    </Box>
  );

  const handleLogout = async () => { setAnchor(null); await logout(); navigate('/login', { replace: true }); };

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', bgcolor: 'background.default' }}>
      <Box component="nav" sx={{ width: { md: drawerW }, flexShrink: { md: 0 } }}>
        <Drawer variant="temporary" open={mobileOpen} onClose={() => setMobileOpen(false)} ModalProps={{ keepMounted: true }}
          sx={{ display: { xs: 'block', md: 'none' }, '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box', border: 'none' } }}>
          {sidebar}
        </Drawer>
        <Drawer variant="permanent" open
          sx={{ display: { xs: 'none', md: 'block' }, '& .MuiDrawer-paper': { width: drawerW, boxSizing: 'border-box', border: 'none', transition: 'width 0.2s ease' } }}>
          {sidebar}
        </Drawer>
      </Box>

      <Box sx={{ flexGrow: 1, minWidth: 0, display: 'flex', flexDirection: 'column' }}>
        <AppBar position="sticky" elevation={0} sx={{ borderBottom: '1px solid #e8edf3', bgcolor: 'rgba(255,255,255,0.9)', backdropFilter: 'blur(8px)' }}>
          <Toolbar sx={{ minHeight: 72, gap: 1.5 }}>
            <IconButton color="inherit" edge="start" onClick={() => setMobileOpen(true)} sx={{ mr: 0.5, display: { md: 'none' } }}>
              <MenuIcon size={22} />
            </IconButton>
            <Box sx={{ flexGrow: 1, minWidth: 0 }}>
              <Typography variant="h6" sx={{ fontWeight: 700, color: '#0f172a', lineHeight: 1.2 }} noWrap>{pageTitle}</Typography>
              <Breadcrumbs sx={{ '& .MuiBreadcrumbs-ol': { flexWrap: 'nowrap' }, '& li': { fontSize: 12 } }}>
                <Link component={RouterLink} to={home} underline="hover" color="inherit" sx={{ fontSize: 12 }}>Home</Link>
                {crumbs.filter(c => c.path !== home).slice(-2).map((c, i, arr) => (
                  i === arr.length - 1
                    ? <Typography key={c.path} color="text.secondary" sx={{ fontSize: 12 }}>{c.label}</Typography>
                    : <Link key={c.path} component={RouterLink} to={c.path} underline="hover" color="inherit" sx={{ fontSize: 12 }}>{c.label}</Link>
                ))}
              </Breadcrumbs>
            </Box>

            <Tooltip title="Notifications">
              <span>
                <IconButton sx={{ color: '#64748b' }} disabled>
                  <Bell size={20} />
                </IconButton>
              </span>
            </Tooltip>

            <Box onClick={(e) => setAnchor(e.currentTarget)} sx={{ display: 'flex', alignItems: 'center', gap: 1.25, cursor: 'pointer', pl: 1.5, borderLeft: '1px solid #e8edf3' }}>
              <Box sx={{ textAlign: 'right', display: { xs: 'none', sm: 'block' } }}>
                <Typography sx={{ fontSize: 13, fontWeight: 700, color: '#0f172a', lineHeight: 1.2 }}>{user?.username}</Typography>
                <Chip label={role} size="small" sx={{ height: 20, fontSize: 10, mt: 0.25, bgcolor: alpha('#2563EB', 0.1), color: '#1d4ed8' }} />
              </Box>
              <Avatar sx={{ width: 38, height: 38, bgcolor: '#172554', fontSize: 14, fontWeight: 700 }}>{initials}</Avatar>
            </Box>
            <Menu anchorEl={anchor} open={Boolean(anchor)} onClose={() => setAnchor(null)} transformOrigin={{ horizontal: 'right', vertical: 'top' }} anchorOrigin={{ horizontal: 'right', vertical: 'bottom' }}>
              <Box sx={{ px: 2, py: 1.5, minWidth: 200 }}>
                <Typography sx={{ fontWeight: 700, fontSize: 14 }}>{user?.username}</Typography>
                <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{user?.email || role}</Typography>
              </Box>
              <Divider />
              <MenuItem onClick={handleLogout} sx={{ color: '#DC2626', mt: 0.5 }}>
                <LogOut size={16} style={{ marginRight: 10 }} /> Sign out
              </MenuItem>
            </Menu>
          </Toolbar>
        </AppBar>

        <Box component="main" sx={{ flexGrow: 1, p: { xs: 2, sm: 3 }, width: '100%', maxWidth: 1600, mx: 'auto' }}>
          <Outlet />
        </Box>
      </Box>
    </Box>
  );
}




