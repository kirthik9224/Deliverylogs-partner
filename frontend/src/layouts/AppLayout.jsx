import { useState, useEffect } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { X, LogOut } from 'lucide-react';
import Navbar from '../components/Navbar/Navbar';
import Sidebar from '../components/Sidebar/Sidebar';
import ProfileAvatar from '../components/ProfileAvatar/ProfileAvatar';
import { NAV_ITEMS, ADMIN_NAV_ITEM } from '../components/Sidebar/navItems';
import BottomNavigation from '../components/BottomNavigation/BottomNavigation';
import { useAuth } from '../hooks/useAuth';
import { partnerService } from '../services/partnerService';

export default function AppLayout({ title, children }) {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const menuItems = user?.role === 'ADMIN' ? [...NAV_ITEMS, ADMIN_NAV_ITEM] : NAV_ITEMS;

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

  return (
    <div className="app-shell">
      <Sidebar />

      <div className="app-main-area">
        <Navbar
          pageTitle={title}
          unreadCount={unreadCount}
          onOpenMobileMenu={() => setMobileMenuOpen(true)}
        />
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
