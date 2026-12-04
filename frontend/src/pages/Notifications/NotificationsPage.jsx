import { useEffect, useState, useCallback } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import NotificationCard from '../../components/NotificationCard/NotificationCard';
import Loading from '../../components/Loading/Loading';
import PaginationBar from '../../components/PaginationBar/PaginationBar';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatStatusLabel } from '../../utils/formatters';

const CATEGORIES = ['ALL', 'NEW_ORDER', 'DELIVERY_UPDATE', 'PAYMENT', 'SHIFT', 'SYSTEM'];

export default function NotificationsPage() {
  const [data, setData] = useState({ content: [], unreadCount: 0, page: 0, totalPages: 0, totalElements: 0 });
  const [category, setCategory] = useState('ALL');
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadNotifications = useCallback(async (page = 0) => {
    setError('');
    try {
      const res = await partnerService.getNotifications(page, 15, category, unreadOnly);
      setData(res);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load notifications.'));
    } finally {
      setLoading(false);
    }
  }, [category, unreadOnly]);

  useEffect(() => {
    loadNotifications(0);
  }, [loadNotifications]);

  const handleMarkRead = async (id) => {
    try {
      await partnerService.markNotificationRead(id);
      await loadNotifications(data.page || 0);
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleMarkAll = async () => {
    try {
      await partnerService.markAllNotificationsRead();
      await loadNotifications(data.page || 0);
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  if (loading) {
    return (
      <AppLayout title="Notifications">
        <Loading label="Loading notifications..." fullScreen />
      </AppLayout>
    );
  }

  return (
    <AppLayout title="Notifications">
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px', marginBottom: '12px' }}>
        <div>
          <h2 className="dl-section-title" style={{ margin: 0 }}>Alerts & Updates</h2>
          <p style={{ margin: '4px 0 0', fontSize: '0.85rem', color: 'var(--dl-text-muted)' }}>
            {data.unreadCount} unread notifications
          </p>
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
          <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: '0.84rem', cursor: 'pointer' }}>
            <input
              type="checkbox"
              checked={unreadOnly}
              onChange={(e) => setUnreadOnly(e.target.checked)}
            />
            Unread only
          </label>
          {data.unreadCount > 0 && (
            <button type="button" className="dl-btn dl-btn-secondary dl-btn-sm" onClick={handleMarkAll}>
              <CheckCheck size={15} /> Mark All Read
            </button>
          )}
        </div>
      </div>

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 16 }}>
        {CATEGORIES.map((cat) => (
          <button
            key={cat}
            type="button"
            className={`dl-btn dl-btn-sm ${category === cat ? 'dl-btn-primary' : 'dl-btn-outline'}`}
            onClick={() => setCategory(cat)}
          >
            {cat === 'ALL' ? 'All Categories' : formatStatusLabel(cat)}
          </button>
        ))}
      </div>

      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      {data.content.length === 0 ? (
        <div className="dl-empty-state">
          <Bell size={36} style={{ color: 'var(--dl-secondary)' }} />
          <h3>No Notifications</h3>
          <p>Try switching filters—order dispatches, delivery updates, payouts, and shift alerts appear here.</p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
          {data.content.map((n) => (
            <NotificationCard key={n.id} notification={n} onMarkRead={handleMarkRead} />
          ))}
          <PaginationBar
            page={data.page || 0}
            totalPages={data.totalPages || 0}
            totalElements={data.totalElements || 0}
            onPageChange={(nextPage) => loadNotifications(nextPage)}
            disabled={loading}
          />
        </div>
      )}
    </AppLayout>
  );
}
