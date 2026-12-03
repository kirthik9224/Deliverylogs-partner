import { NavLink } from 'react-router-dom';
import { LayoutDashboard, ClipboardList, Navigation, Wallet, User } from 'lucide-react';

const MOBILE_TABS = [
  { to: '/dashboard', label: 'Home', icon: LayoutDashboard },
  { to: '/assignments', label: 'Orders', icon: ClipboardList },
  { to: '/tracking', label: 'Track', icon: Navigation },
  { to: '/earnings', label: 'Earnings', icon: Wallet },
  { to: '/profile', label: 'Profile', icon: User },
];

export default function BottomNavigation() {
  return (
    <nav
      aria-label="Mobile bottom navigation"
      className="dl-mobile-bottom-nav"
      style={{
        position: 'fixed',
        bottom: 0,
        left: 0,
        right: 0,
        height: 'var(--dl-bottom-nav-height)',
        background: 'var(--dl-bg)',
        borderTop: '1px solid var(--dl-border)',
        display: 'grid',
        gridTemplateColumns: 'repeat(5, minmax(0, 1fr))',
        zIndex: 40,
        paddingBottom: 'env(safe-area-inset-bottom)',
      }}
    >
      {MOBILE_TABS.map(({ to, label, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          style={({ isActive }) => ({
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'center',
            gap: '4px',
            fontSize: '0.72rem',
            fontWeight: isActive ? 700 : 500,
            color: isActive ? 'var(--dl-primary)' : 'var(--dl-text-muted)',
          })}
        >
          <Icon size={20} />
          <span>{label}</span>
        </NavLink>
      ))}
    </nav>
  );
}
