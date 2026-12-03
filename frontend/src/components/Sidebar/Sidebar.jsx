import { NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  ClipboardList,
  Navigation,
  Wallet,
  CreditCard,
  History,
  MessageSquareWarning,
  Link2,
  CalendarClock,
  Bell,
  HelpCircle,
  User,
  LogOut,
  Truck,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export const NAV_ITEMS = [
  { to: '/dashboard', label: 'Home Dashboard', icon: LayoutDashboard },
  { to: '/assignments', label: 'Assignments', icon: ClipboardList },
  { to: '/tracking', label: 'Order Tracking', icon: Navigation },
  { to: '/earnings', label: 'My Earnings', icon: Wallet },
  { to: '/wallet', label: 'Wallet & Salary', icon: CreditCard },
  { to: '/history', label: 'History & Reviews', icon: History },
  { to: '/complaints', label: 'Complaints & Issues', icon: MessageSquareWarning },
  { to: '/shifts', label: 'My Shifts', icon: CalendarClock },
  { to: '/accounts', label: 'Account Linking', icon: Link2 },
  { to: '/notifications', label: 'Notifications', icon: Bell },
  { to: '/support', label: 'Support', icon: HelpCircle },
  { to: '/profile', label: 'Profile', icon: User },
];

export default function Sidebar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <aside
      className="dl-desktop-sidebar"
      style={{
        width: 'var(--dl-sidebar-width)',
        background: 'var(--dl-bg)',
        borderRight: '1px solid var(--dl-border)',
        display: 'flex',
        flexDirection: 'column',
        position: 'sticky',
        top: 0,
        height: '100vh',
        flexShrink: 0,
      }}
    >
      <div
        style={{
          height: 'var(--dl-header-height)',
          padding: '0 20px',
          display: 'flex',
          alignItems: 'center',
          gap: '10px',
          borderBottom: '1px solid var(--dl-border)',
        }}
      >
        <div
          style={{
            width: 36,
            height: 36,
            borderRadius: '11px',
            background: 'var(--dl-primary)',
            color: '#FFFFFF',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          <Truck size={20} />
        </div>
        <div>
          <div style={{ fontWeight: 700, fontSize: '1.05rem', color: 'var(--dl-primary-dark)' }}>
            DeliveryLog
          </div>
          <div style={{ fontSize: '0.72rem', color: 'var(--dl-text-muted)' }}>
            {user?.partnerCode || 'Partner Console'}
          </div>
        </div>
      </div>

      <nav style={{ flex: 1, padding: '14px 12px', overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: '4px' }}>
        {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            style={({ isActive }) => ({
              display: 'flex',
              alignItems: 'center',
              gap: '11px',
              padding: '10px 13px',
              borderRadius: '12px',
              fontSize: '0.9rem',
              fontWeight: isActive ? 600 : 500,
              color: isActive ? '#FFFFFF' : 'var(--dl-text)',
              background: isActive ? 'var(--dl-primary)' : 'transparent',
              transition: 'background-color 0.15s ease',
            })}
          >
            <Icon size={18} />
            <span>{label}</span>
          </NavLink>
        ))}
      </nav>

      <div style={{ padding: '12px', borderTop: '1px solid var(--dl-border)' }}>
        <button
          type="button"
          className="dl-btn dl-btn-outline dl-btn-block"
          onClick={() => {
            logout();
            navigate('/login');
          }}
        >
          <LogOut size={16} /> Sign Out
        </button>
      </div>
    </aside>
  );
}
