export default function DashboardCard({ title, value, subtitle, icon: Icon, tone = 'primary', onClick }) {
  const palette = {
    primary: { bg: '#EAF1F6', color: '#45749B' },
    success: { bg: '#EAF7F1', color: '#1F8A5B' },
    warning: { bg: '#FFF5E6', color: '#B86E00' },
    secondary: { bg: '#EEF4F8', color: '#355C7D' },
  }[tone] || { bg: '#EAF1F6', color: '#45749B' };

  return (
    <div
      className="dl-card"
      onClick={onClick}
      role={onClick ? 'button' : undefined}
      tabIndex={onClick ? 0 : undefined}
      onKeyDown={onClick ? (e) => e.key === 'Enter' && onClick() : undefined}
      style={{
        cursor: onClick ? 'pointer' : 'default',
        display: 'flex',
        flexDirection: 'column',
        gap: '10px',
        transition: 'transform 0.12s ease, box-shadow 0.12s ease',
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
        <span style={{ fontSize: '0.82rem', fontWeight: 600, color: 'var(--dl-text-muted)' }}>{title}</span>
        {Icon && (
          <div
            style={{
              width: 34,
              height: 34,
              borderRadius: '10px',
              background: palette.bg,
              color: palette.color,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <Icon size={18} />
          </div>
        )}
      </div>
      <div style={{ fontSize: '1.45rem', fontWeight: 700, color: 'var(--dl-text)', lineHeight: 1.15 }}>
        {value}
      </div>
      {subtitle && (
        <div style={{ fontSize: '0.78rem', color: 'var(--dl-text-muted)' }}>{subtitle}</div>
      )}
    </div>
  );
}
