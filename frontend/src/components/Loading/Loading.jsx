import { Loader2 } from 'lucide-react';

export default function Loading({ label = 'Loading DeliveryLog...', fullScreen = false }) {
  return (
    <div
      role="status"
      aria-live="polite"
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        gap: '12px',
        padding: fullScreen ? '64px 24px' : '36px 16px',
        minHeight: fullScreen ? '70vh' : 'auto',
        color: 'var(--dl-text-muted)',
      }}
    >
      <Loader2
        size={30}
        style={{ color: 'var(--dl-primary)', animation: 'spin 1s linear infinite' }}
      />
      <span style={{ fontSize: '0.92rem', fontWeight: 500 }}>{label}</span>
      <style>{`@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }`}</style>
    </div>
  );
}
