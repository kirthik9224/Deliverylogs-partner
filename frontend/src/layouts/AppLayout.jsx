import { useState, useEffect } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { X, LogOut, WifiOff } from 'lucide-react';
import Navbar from '../components/Navbar/Navbar';
import Sidebar from '../components/Sidebar/Sidebar';
import ProfileAvatar from '../components/ProfileAvatar/ProfileAvatar';
import { NAV_ITEMS, ADMIN_NAV_ITEM } from '../components/Sidebar/navItems';
import BottomNavigation from '../components/BottomNavigation/BottomNavigation';
import { useAuth } from '../hooks/useAuth';
import { useRealtimeEvents } from '../hooks/useRealtimeEvents';
import { partnerService } from '../services/partnerService';

export default function AppLayout({ title, children }) {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [isOnline, setIsOnline] = useState(() =>
    typeof navigator !== 'undefined' && typeof navigator.onLine === 'boolean' ? navigator.onLine : true
  );
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const menuItems = user?.role === 'ADMIN' ? [...NAV_ITEMS, ADMIN_NAV_ITEM] : NAV_ITEMS;

  useEffect(() => {
    const handleOnline = () => setIsOnline(true);
    const handleOffline = () => setIsOnline(false);
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, []);

  useEffect(() => {
    let active = true;
    partnerService
      .getNotifications(0, 5)
      .then((res) => {
        if (active) setUnreadCount(res.unreadCount || 0);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [title]);

  useRealtimeEvents(
    (eventType) => {
      if (eventType === 'NOTIFICATION' || eventType === 'ORDER_ASSIGNED' || eventType === 'SHIFT_REMINDER' || eventType === 'POLL_SYNC') {
        partnerService
          .getNotifications(0, 5)
          .then((res) => setUnreadCount(res.unreadCount || 0))
          .catch(() => {});
      }
    },
    Boolean(user)
  );

  return (
    <div className="app-shell">
      <Sidebar />

      <div className="app-main-area">
        <Navbar
          pageTitle={title}
          unreadCount={unreadCount}
          onOpenMobileMenu={() => setMobileMenuOpen(true)}
        />
        {!isOnline && (
          <div className="dl-alert dl-alert-warning" role="status" style={{ margin: '10px 16px 0' }}>
            <WifiOff size={16} style={{ flexShrink: 0 }} />
            <div style={{ flex: 1 }}>
              You appear to be offline. Live sync and status updates will resume once your connection is restored.
            </div>
            <button
              type="button"
              className="dl-btn dl-btn-outline dl-btn-sm"
              onClick={() => window.location.reload()}
            >
              Retry
            </button>
          </div>
        )}
        <main className="app-content">{children}</main>
      </div>

      <BottomNavigation />

      {mobileMenuOpen && (
        <div
          className="dl-modal-backdrop"
          style={{ justifyContent: 'flex-start', padding: 0 }}
          onClick={() => setMobileMenuOpen(false)}
        >
          <div
            style={{
              width: '270px',
              height: '100%',
              background: 'var(--dl-bg)',
              padding: '16px',
              display: 'flex',
              flexDirection: 'column',
              gap: '8px',
              overflowY: 'auto',
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '8px' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                <ProfileAvatar
                  fullName={user?.fullName || 'Partner'}
                  photoUrl={user?.profilePhotoUrl}
                  size={34}
                  borderRadius="10px"
                  fontSize="0.9rem"
                />
                <div>
                  <strong style={{ fontSize: '0.96rem', color: 'var(--dl-primary-dark)', display: 'block' }}>
                    {user?.fullName || 'DeliveryLog Menu'}
                  </strong>
                  <span style={{ fontSize: '0.72rem', color: 'var(--dl-text-muted)' }}>
                    {user?.partnerCode || 'Partner'}
                  </span>
                </div>
              </div>
              <button
                type="button"
                className="dl-btn dl-btn-outline dl-btn-sm"
                onClick={() => setMobileMenuOpen(false)}
                aria-label="Close menu"
              >
                <X size={16} />
              </button>
            </div>

            {menuItems.map(({ to, label, icon: Icon }) => (
              <NavLink
                key={to}
                to={to}
                onClick={() => setMobileMenuOpen(false)}
                style={({ isActive }) => ({
                  display: 'flex',
                  alignItems: 'center',
                  gap: '10px',
                  padding: '10px 12px',
                  borderRadius: '12px',
                  fontSize: '0.9rem',
                  fontWeight: isActive ? 600 : 500,
                  background: isActive ? 'var(--dl-primary)' : 'transparent',
                  color: isActive ? '#FFFFFF' : 'var(--dl-text)',
                })}
              >
                <Icon size={18} />
                <span>{label}</span>
              </NavLink>
            ))}

            <button
              type="button"
              className="dl-btn dl-btn-danger dl-btn-block"
              style={{ marginTop: 'auto' }}
              onClick={() => {
                setMobileMenuOpen(false);
                logout();
                navigate('/login');
              }}
            >
              <LogOut size={16} /> Sign Out
            </button>
          </div>
        </div>
      )}

      <style>{`
        .dl-desktop-sidebar { display: none !important; }
        .dl-desktop-only { display: none !important; }
        .dl-mobile-only { display: inline-flex !important; }
        .dl-mobile-bottom-nav { display: grid !important; }
        @media (min-width: 960px) {
          .dl-desktop-sidebar { display: flex !important; }
          .dl-desktop-only { display: inline-flex !important; }
          .dl-mobile-only { display: none !important; }
          .dl-mobile-bottom-nav { display: none !important; }
        }
      `}</style>
    </div>
  );
}
