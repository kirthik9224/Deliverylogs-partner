import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, CheckCircle2, MapPin, ShieldCheck, Truck, Wallet } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export default function WelcomePage() {
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();

  return (
    <div
      style={{
        minHeight: '100vh',
        background: 'var(--dl-bg-light)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '24px 16px',
      }}
    >
      <div
        className="dl-card"
        style={{
          width: '100%',
          maxWidth: '460px',
          padding: '32px 26px',
          display: 'flex',
          flexDirection: 'column',
          gap: '22px',
          boxShadow: 'var(--dl-shadow-md)',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
          <div
            style={{
              width: 48,
              height: 48,
              borderRadius: '14px',
              background: 'var(--dl-primary)',
              color: '#FFFFFF',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Truck size={26} />
          </div>
          <div>
            <div style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--dl-primary-dark)' }}>
              DeliveryLog
            </div>
            <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
              Partner Operations Hub
            </div>
          </div>
        </div>

        <div
          style={{
            background: 'linear-gradient(135deg, #45749B 0%, #6A93B5 100%)',
            borderRadius: '16px',
            padding: '22px 20px',
            color: '#FFFFFF',
          }}
        >
          <span
            style={{
              display: 'inline-block',
              background: 'rgba(255,255,255,0.2)',
              padding: '4px 10px',
              borderRadius: '999px',
              fontSize: '0.74rem',
              fontWeight: 600,
              marginBottom: '10px',
            }}
          >
            All-in-One Partner Workspace
          </span>
          <h1 style={{ margin: '0 0 8px', fontSize: '1.45rem', lineHeight: 1.25 }}>
            Welcome back, Delivery Partner
          </h1>
          <p style={{ margin: 0, fontSize: '0.9rem', color: 'rgba(255,255,255,0.9)', lineHeight: 1.5 }}>
            Manage Zomato, Swiggy, and Amazon assignments, track active deliveries, monitor shifts, and verify your daily earnings in one clean dashboard.
          </p>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', fontSize: '0.88rem' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <MapPin size={18} style={{ color: 'var(--dl-primary)', flexShrink: 0 }} />
            <span>Step-by-step pickup & drop-off order tracking</span>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <Wallet size={18} style={{ color: 'var(--dl-primary)', flexShrink: 0 }} />
            <span>Transparent per-order payouts, incentives, and bonuses</span>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <ShieldCheck size={18} style={{ color: 'var(--dl-primary)', flexShrink: 0 }} />
            <span>Protected JWT authentication & verified delivery proofs</span>
          </div>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', paddingTop: '4px' }}>
          <button
            type="button"
            className="dl-btn dl-btn-primary dl-btn-block"
            onClick={() => navigate(isAuthenticated ? '/dashboard' : '/login')}
          >
            Let&apos;s Track <ArrowRight size={18} />
          </button>

          <div style={{ display: 'flex', gap: '10px' }}>
            <Link to="/login" className="dl-btn dl-btn-outline" style={{ flex: 1 }}>
              Login
            </Link>
            <Link to="/register" className="dl-btn dl-btn-secondary" style={{ flex: 1 }}>
              <CheckCircle2 size={16} /> Register
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
