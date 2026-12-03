import { Bell, CheckCircle2, CreditCard, Package, CalendarClock } from 'lucide-react';
import { formatDateTime } from '../../utils/formatters';

const CATEGORY_ICON = {
  NEW_ORDER: Package,
  ORDER_ACCEPTED: CheckCircle2,
  DELIVERY_UPDATE: Bell,
  PAYMENT: CreditCard,
  SHIFT: CalendarClock,
};

export default function NotificationCard({ notification, onMarkRead }) {
  const Icon = CATEGORY_ICON[notification.category] || Bell;

  return (
    <div
      className="dl-card"
      style={{
        display: 'flex',
        alignItems: 'flex-start',
        gap: '12px',
        background: notification.isRead ? 'var(--dl-bg)' : '#F2F7FB',
        borderColor: notification.isRead ? 'var(--dl-border)' : '#B7CDE0',
      }}
    >
      <div
        style={{
          width: 38,
          height: 38,
          borderRadius: '12px',
          background: notification.isRead ? 'var(--dl-bg-light)' : 'var(--dl-primary)',
          color: notification.isRead ? 'var(--dl-primary)' : '#FFFFFF',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          flexShrink: 0,
        }}
      >
        <Icon size={18} />
      </div>

      <div style={{ flex: 1, minWidth: 0 }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
          <strong style={{ fontSize: '0.94rem' }}>{notification.title}</strong>
          {!notification.isRead && (
            <span className="dl-badge dl-badge-primary">Unread</span>
          )}
        </div>
        <p style={{ margin: '5px 0 8px', fontSize: '0.86rem', color: 'var(--dl-text-muted)', lineHeight: 1.45 }}>
          {notification.message}
        </p>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
          <span style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>
            {formatDateTime(notification.createdAt)}
          </span>
          {!notification.isRead && onMarkRead && (
            <button
              type="button"
              className="dl-btn dl-btn-outline dl-btn-sm"
              onClick={() => onMarkRead(notification.id)}
            >
              Mark as read
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
