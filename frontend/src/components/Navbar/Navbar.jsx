import { Bell, LogOut, Menu, Truck } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

export default function Navbar({ pageTitle, unreadCount = 0, onOpenMobileMenu }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const statusColor =
    user?.availabilityStatus === 'ONLINE'
      ? '#1F8A5B'
      : user?.availabilityStatus === 'ON_DELIVERY'
      ? '#45749B'
      : '#6B7280';

  return (
    <header
      style={{
        height: 'var(--dl-header-height)',
        background: 'var(--dl-bg)',
        borderBottom: '1px solid var(--dl-border)',
        padding: '0 16px',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        gap: '12px',
        position: 'sticky',
        top: 0,
        zIndex: 30,
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: '10px', minWidth: 0 }}>
        <button
          type="button"
          className="dl-mobile-only dl-btn dl-btn-outline dl-btn-sm"
          onClick={onOpenMobileMenu}
          aria-label="Open navigation menu"
          style={{ padding: '8px' }}
        >
          <Menu size={18} />
        </button>

        <div
          className="dl-mobile-only"
          style={{
            width: 32,
            height: 32,
            borderRadius: '10px',
            background: 'var(--dl-primary)',
            color: '#FFFFFF',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            flexShrink: 0,
          }}
        >
          <Truck size={17} />
        </div>

        <h1
          style={{
            margin: 0,
            fontSize: '1.08rem',
            fontWeight: 700,
            color: 'var(--dl-text)',
            whiteSpace: 'nowrap',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
          }}
        >
          {pageTitle}
        </h1>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
        {user?.availabilityStatus && (
          <span
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '6px',
              padding: '5px 11px',
              borderRadius: '999px',
              background: 'var(--dl-bg-light)',
              border: '1px solid var(--dl-border)',
              fontSize: '0.78rem',
              fontWeight: 600,
            }}
          >
            <span
              style={{
                width: 8,
                height: 8,
                borderRadius: '50%',
                background: statusColor,
              }}
            />
            {user.availabilityStatus.replace('_', ' ')}
          </span>
        )}

        <button
          type="button"
          className="dl-btn dl-btn-outline dl-btn-sm"
          onClick={() => navigate('/notifications')}
          aria-label="Notifications"
          style={{ position: 'relative', padding: '8px 10px' }}
        >
          <Bell size={17} />
          {unreadCount > 0 && (
            <span
              style={{
                position: 'absolute',
                top: -4,
                right: -4,
                minWidth: 18,
                height: 18,
                borderRadius: '999px',
                background: 'var(--dl-primary)',
                color: '#FFFFFF',
                fontSize: '0.68rem',
                fontWeight: 700,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                padding: '0 4px',
              }}
            >
              {unreadCount > 9 ? '9+' : unreadCount}
            </span>
          )}
        </button>

        <button
          type="button"
          className="dl-desktop-only dl-btn dl-btn-outline dl-btn-sm"
          onClick={() => navigate('/profile')}
          style={{ gap: '8px' }}
        >
          <span
            style={{
              width: 24,
              height: 24,
              borderRadius: '50%',
              background: 'var(--dl-primary)',
              color: '#FFFFFF',
              fontSize: '0.74rem',
              fontWeight: 700,
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            {(user?.fullName || 'D')[0].toUpperCase()}
          </span>
          <span>{user?.fullName?.split(' ')[0] || 'Partner'}</span>
        </button>

        <button
          type="button"
          className="dl-desktop-only dl-btn dl-btn-outline dl-btn-sm"
          onClick={() => {
            logout();
            navigate('/login');
          }}
          title="Logout"
          aria-label="Logout"
        >
          <LogOut size={16} />
        </button>
      </div>
    </header>
  );
}
