import { formatCurrency, formatDateTime, getPlatformMeta } from '../../utils/formatters';

export default function EarningsCard({ item }) {
  const platform = item.platform ? getPlatformMeta(item.platform) : null;
  const extras = Number(item.incentiveAmount || 0) + Number(item.bonusAmount || 0);

  return (
    <div
      className="dl-card"
      style={{
        padding: '14px 16px',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        gap: '12px',
      }}
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', minWidth: 0 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
          {platform && (
            <span
              style={{
                padding: '2px 8px',
                borderRadius: '999px',
                background: platform.bg,
                color: platform.color,
                fontSize: '0.72rem',
                fontWeight: 700,
              }}
            >
              {platform.label}
            </span>
          )}
          <span style={{ fontWeight: 600, fontSize: '0.92rem' }}>
            {item.orderCode || item.earningType}
          </span>
        </div>
        <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
          {item.description || 'Delivery earnings'}
        </div>
        <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>
          {formatDateTime(item.earnedAt)}
          {extras > 0 && ` • Base ${formatCurrency(item.baseAmount)} + Extras ${formatCurrency(extras)}`}
        </div>
      </div>

      <div style={{ textAlign: 'right', flexShrink: 0 }}>
        <div style={{ fontWeight: 700, fontSize: '1.05rem', color: 'var(--dl-success)' }}>
          +{formatCurrency(item.totalAmount)}
        </div>
      </div>
    </div>
  );
}
