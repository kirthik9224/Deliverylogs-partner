import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Truck } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export default function SplashPage() {
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();

  useEffect(() => {
    const timer = setTimeout(() => {
      navigate(isAuthenticated ? '/dashboard' : '/welcome', { replace: true });
    }, 1500);
    return () => clearTimeout(timer);
  }, [isAuthenticated, navigate]);

  return (
    <div
      style={{
        minHeight: '100vh',
        background: 'linear-gradient(160deg, #45749B 0%, #355C7D 65%, #2B4B66 100%)',
        color: '#FFFFFF',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '24px',
        textAlign: 'center',
      }}
    >
      <div
        style={{
          width: 84,
          height: 84,
          borderRadius: '24px',
          background: 'rgba(255, 255, 255, 0.16)',
          border: '1px solid rgba(255, 255, 255, 0.28)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          marginBottom: '20px',
          animation: 'pulseLogo 1.4s ease-in-out infinite',
        }}
      >
        <Truck size={42} />
      </div>

      <h1 style={{ margin: '0 0 8px', fontSize: '2rem', fontWeight: 700, letterSpacing: '-0.02em' }}>
        DeliveryLog
      </h1>
      <p style={{ margin: '0 0 28px', color: 'rgba(255,255,255,0.85)', fontSize: '0.96rem' }}>
        Centralized Delivery Partner & Order Tracking Platform
      </p>

      <div
        style={{
          width: 140,
          height: 5,
          borderRadius: '999px',
          background: 'rgba(255,255,255,0.22)',
          overflow: 'hidden',
        }}
      >
        <div
          style={{
            width: '55%',
            height: '100%',
            borderRadius: '999px',
            background: '#FFFFFF',
            animation: 'splashProgress 1.2s ease-in-out infinite',
          }}
        />
      </div>

      <button
        type="button"
        onClick={() => navigate('/welcome', { replace: true })}
        style={{
          marginTop: '28px',
          background: 'transparent',
          border: '1px solid rgba(255,255,255,0.35)',
          color: '#FFFFFF',
          borderRadius: '999px',
          padding: '8px 18px',
          fontSize: '0.84rem',
        }}
      >
        Continue
      </button>

      <style>{`
        @keyframes pulseLogo {
          0%, 100% { transform: scale(1); }
          50% { transform: scale(1.06); }
        }
        @keyframes splashProgress {
          0% { transform: translateX(-100%); }
          100% { transform: translateX(200%); }
        }
      `}</style>
    </div>
  );
}
