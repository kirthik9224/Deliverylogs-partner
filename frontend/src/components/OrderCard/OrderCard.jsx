import { Clock, MapPin, Navigation, IndianRupee, ChevronRight } from 'lucide-react';
import { formatCurrency, formatStatusLabel, getPlatformMeta, getStatusBadgeClass } from '../../utils/formatters';

export default function OrderCard({ order, actions, onInspect }) {
  const platform = getPlatformMeta(order.platform);

  return (
    <div className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px', flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
          <span
            style={{
              padding: '4px 10px',
              borderRadius: '999px',
              background: platform.bg,
              color: platform.color,
              fontWeight: 700,
              fontSize: '0.75rem',
            }}
          >
            {platform.label}
          </span>
          <span style={{ fontWeight: 700, fontSize: '0.95rem' }}>{order.orderCode}</span>
        </div>
        <span className={`dl-badge ${getStatusBadgeClass(order.status)}`}>
          {formatStatusLabel(order.status)}
        </span>
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', gap: '8px', fontSize: '0.88rem' }}>
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: '8px' }}>
          <MapPin size={16} style={{ color: 'var(--dl-primary)', marginTop: 2, flexShrink: 0 }} />
          <div>
            <div style={{ fontWeight: 600 }}>Pickup: {order.pickupName}</div>
            <div style={{ color: 'var(--dl-text-muted)', fontSize: '0.82rem' }}>{order.pickupAddress}</div>
          </div>
        </div>
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: '8px' }}>
          <Navigation size={16} style={{ color: 'var(--dl-success)', marginTop: 2, flexShrink: 0 }} />
          <div>
            <div style={{ fontWeight: 600 }}>Drop-off: {order.customerName}</div>
            <div style={{ color: 'var(--dl-text-muted)', fontSize: '0.82rem' }}>{order.dropoffAddress}</div>
          </div>
        </div>
      </div>

      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(3, minmax(0, 1fr))',
          gap: '8px',
          padding: '10px 12px',
          background: 'var(--dl-bg-light)',
          borderRadius: '12px',
          fontSize: '0.82rem',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: '5px' }}>
          <Navigation size={14} style={{ color: 'var(--dl-primary)' }} />
          <span><strong>{order.estimatedDistanceKm}</strong> km</span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '5px' }}>
          <Clock size={14} style={{ color: 'var(--dl-primary)' }} />
          <span><strong>{order.estimatedDurationMin}</strong> min</span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '4px', justifyContent: 'flex-end', color: 'var(--dl-success)', fontWeight: 700 }}>
          <IndianRupee size={14} />
          <span>{formatCurrency(order.estimatedEarnings, false)}</span>
        </div>
      </div>

      {order.orderItemsSummary && (
        <div style={{ fontSize: '0.82rem', color: 'var(--dl-text-muted)' }}>
          <strong>Items ({order.itemCount}):</strong> {order.orderItemsSummary}
        </div>
      )}

      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px', flexWrap: 'wrap', paddingTop: '4px' }}>
        {onInspect && (
          <button type="button" className="dl-btn dl-btn-outline dl-btn-sm" onClick={() => onInspect(order)}>
            Order Details <ChevronRight size={15} />
          </button>
        )}
        {actions && <div style={{ display: 'flex', gap: '8px', marginLeft: 'auto' }}>{actions}</div>}
      </div>
    </div>
  );
}
