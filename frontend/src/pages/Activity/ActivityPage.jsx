import { useCallback, useEffect, useState } from 'react';
import { Activity, RefreshCw } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import PaginationBar from '../../components/PaginationBar/PaginationBar';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatDateTime, formatStatusLabel } from '../../utils/formatters';

export default function ActivityPage() {
  const [data, setData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadFeed = useCallback(async (page = 0) => {
    setError('');
    try {
      const res = await partnerService.getActivityFeed(page, 15);
      setData(res || { content: [], page: 0, totalPages: 0, totalElements: 0 });
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load partner activity log.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadFeed(0);
  }, [loadFeed]);

  if (loading) {
    return (
      <AppLayout title="Activity Log">
        <Loading label="Loading partner activity timeline..." fullScreen />
      </AppLayout>
    );
  }

  return (
    <AppLayout title="Activity Log">
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, marginBottom: 16 }}>
        <div>
          <h2 className="dl-section-title" style={{ margin: 0 }}>Operational Activity History</h2>
          <p style={{ margin: '4px 0 0', fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>
            Unified chronological log of deliveries, shifts, dispatches, and attendance check-ins.
          </p>
        </div>
        <button type="button" className="dl-btn dl-btn-outline dl-btn-sm" onClick={() => loadFeed(data.page || 0)}>
          <RefreshCw size={14} /> Refresh
        </button>
      </div>

      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: 14 }}>
          {error}
        </div>
      )}

      {(data.content || []).length === 0 ? (
        <div className="dl-empty-state">
          <Activity size={36} style={{ color: 'var(--dl-secondary)' }} />
          <h3>No Recorded Activity Yet</h3>
          <p>Accept orders, check in for attendance, or complete shifts to build your activity trail.</p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {data.content.map((item) => (
            <div key={item.id} className="dl-card" style={{ padding: '12px 14px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
                <strong>{item.title}</strong>
                <span className="dl-badge dl-badge-primary">{formatStatusLabel(item.activityType)}</span>
              </div>
              <p style={{ margin: '6px 0 4px', fontSize: '0.86rem' }}>{item.description}</p>
              <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>
                {formatDateTime(item.occurredAt)}
              </div>
            </div>
          ))}
          <PaginationBar
            page={data.page || 0}
            totalPages={data.totalPages || 0}
            totalElements={data.totalElements || 0}
            onPageChange={(nextPage) => loadFeed(nextPage)}
            disabled={loading}
          />
        </div>
      )}
    </AppLayout>
  );
}
