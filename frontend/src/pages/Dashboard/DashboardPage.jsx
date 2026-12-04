import { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Bell,
  CalendarClock,
  CheckCircle2,
  ClipboardList,
  CreditCard,
  IndianRupee,
  Link2,
  MessageSquareWarning,
  Navigation,
  Power,
  TrendingUp,
  Wallet,
} from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import DashboardCard from '../../components/DashboardCard/DashboardCard';
import OrderCard from '../../components/OrderCard/OrderCard';
import Loading from '../../components/Loading/Loading';
import { useAuth } from '../../hooks/useAuth';
import { useRealtimeEvents } from '../../hooks/useRealtimeEvents';
import { orderService } from '../../services/orderService';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatCurrency } from '../../utils/formatters';

export default function DashboardPage() {
  const navigate = useNavigate();
  const { updateLocalUser } = useAuth();

  const [summary, setSummary] = useState(null);
  const [period, setPeriod] = useState('WEEKLY');
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toggling, setToggling] = useState(false);

  const loadDashboard = useCallback(async () => {
    setError('');
    try {
      const [data, periodRes] = await Promise.all([
        orderService.getDashboardSummary(),
        partnerService.getPartnerAnalytics(period),
      ]);
      setSummary(data);
      setAnalytics(periodRes);
      if (data?.partner) {
        updateLocalUser(data.partner);
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load dashboard data.'));
    } finally {
      setLoading(false);
    }
  }, [period, updateLocalUser]);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  useRealtimeEvents(
    (eventType) => {
      if (eventType === 'ORDER_UPDATE' || eventType === 'ORDER_ASSIGNED' || eventType === 'SHIFT_SCHEDULED') {
        loadDashboard();
      }
    },
    true
  );

  const handleToggleAvailability = async () => {
    if (!summary?.partner || toggling) return;
    const current = summary.partner.availabilityStatus;
    if (current === 'ON_DELIVERY') return;
    const next = current === 'ONLINE' ? 'OFFLINE' : 'ONLINE';
    setToggling(true);
    try {
      const updated = await partnerService.updateAvailability(next);
      setSummary((prev) => ({ ...prev, partner: updated }));
      updateLocalUser(updated);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not update availability status.'));
    } finally {
      setToggling(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Home Dashboard">
        <Loading label="Loading partner dashboard..." fullScreen />
      </AppLayout>
    );
  }

  const partner = summary?.partner;
  const isOnline = partner?.availabilityStatus === 'ONLINE';
  const isOnDelivery = partner?.availabilityStatus === 'ON_DELIVERY';

  return (
    <AppLayout title="Home Dashboard">
      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      {/* Partner Welcome & Availability Banner */}
      <section
        className="dl-card"
        style={{
          background: 'linear-gradient(135deg, #45749B 0%, #5B88AD 100%)',
          color: '#FFFFFF',
          border: 'none',
          marginBottom: '18px',
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '16px',
        }}
      >
        <div>
          <div style={{ fontSize: '0.82rem', color: 'rgba(255,255,255,0.85)', marginBottom: '4px' }}>
            {partner?.partnerCode} • {partner?.city} ({partner?.deliveryZone})
          </div>
          <h2 style={{ margin: '0 0 6px', fontSize: '1.35rem', fontWeight: 700 }}>
            Hello, {partner?.fullName || 'Partner'}
          </h2>
          <div style={{ fontSize: '0.86rem', color: 'rgba(255,255,255,0.9)' }}>
            {partner?.vehicleType} ({partner?.vehicleNumber}) • Rating ★ {partner?.rating}
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
          <button
            type="button"
            className="dl-btn"
            disabled={toggling || isOnDelivery}
            onClick={handleToggleAvailability}
            style={{
              background: isOnline || isOnDelivery ? '#FFFFFF' : 'rgba(255,255,255,0.16)',
              color: isOnline || isOnDelivery ? '#222222' : '#FFFFFF',
              borderColor: 'rgba(255,255,255,0.35)',
            }}
          >
            <Power size={16} color={isOnline ? '#1F8A5B' : isOnDelivery ? '#45749B' : '#FFFFFF'} />
            {isOnDelivery
              ? 'On Active Delivery'
              : isOnline
              ? 'Online (Tap to go Offline)'
              : 'Offline (Tap to go Online)'}
          </button>
        </div>
      </section>

      {/* Primary KPI Grid */}
      <section className="dl-grid-stats" style={{ marginBottom: '20px' }}>
        <DashboardCard
          title="New Assignments"
          value={summary?.newAssignmentsCount ?? 0}
          subtitle="Awaiting accept / reject"
          icon={ClipboardList}
          tone="warning"
          onClick={() => navigate('/assignments')}
        />
        <DashboardCard
          title="Active Deliveries"
          value={summary?.activeDeliveriesCount ?? 0}
          subtitle="Currently in progress"
          icon={Navigation}
          tone="primary"
          onClick={() => navigate('/tracking')}
        />
        <DashboardCard
          title="Today's Earnings"
          value={formatCurrency(summary?.todaysEarnings)}
          subtitle={`${summary?.completedDeliveriesCount ?? 0} total completed`}
          icon={IndianRupee}
          tone="success"
          onClick={() => navigate('/earnings')}
        />
        <DashboardCard
          title="Weekly Earnings"
          value={formatCurrency(summary?.weeklyEarnings)}
          subtitle="Last 7 days settled + pending"
          icon={TrendingUp}
          tone="secondary"
          onClick={() => navigate('/earnings')}
        />
      </section>

      {/* Performance Analytics (V2 Period Selector + Platform Breakdown) */}
      {(summary?.performance || analytics) && (
        <section className="dl-card" style={{ marginBottom: '22px' }}>
          <div className="dl-card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
            <div>
              <h2 className="dl-card-title" style={{ margin: 0 }}>Partner Performance Analytics</h2>
              <span style={{ fontSize: '0.78rem', color: 'var(--dl-text-muted)' }}>
                {analytics ? `${analytics.period} window (${analytics.fromDate} → ${analytics.toDate})` : 'Live delivery metrics'}
              </span>
            </div>
            <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
              {['DAILY', 'WEEKLY', 'MONTHLY'].map((p) => (
                <button
                  key={p}
                  type="button"
                  className={`dl-btn dl-btn-sm ${period === p ? 'dl-btn-primary' : 'dl-btn-outline'}`}
                  onClick={() => setPeriod(p)}
                >
                  {p}
                </button>
              ))}
            </div>
          </div>
          <div className="dl-grid-stats">
            <div style={{ padding: '10px 12px', borderRadius: '12px', background: 'var(--dl-bg-light)' }}>
              <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>Completion Rate</div>
              <div style={{ fontSize: '1.18rem', fontWeight: 700, color: 'var(--dl-success)' }}>
                {analytics?.completionRatePct ?? summary?.performance?.completionRatePct}%
              </div>
            </div>
            <div style={{ padding: '10px 12px', borderRadius: '12px', background: 'var(--dl-bg-light)' }}>
              <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>On-Time Rate</div>
              <div style={{ fontSize: '1.18rem', fontWeight: 700, color: 'var(--dl-primary-dark)' }}>
                {analytics?.onTimeRatePct ?? summary?.performance?.onTimeRatePct}%
              </div>
            </div>
            <div style={{ padding: '10px 12px', borderRadius: '12px', background: 'var(--dl-bg-light)' }}>
              <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>Avg Delivery Time</div>
              <div style={{ fontSize: '1.18rem', fontWeight: 700 }}>
                {summary?.performance?.averageDeliveryMinutes ?? 0} min
              </div>
            </div>
            <div style={{ padding: '10px 12px', borderRadius: '12px', background: 'var(--dl-bg-light)' }}>
              <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>Cancellation / Rejection</div>
              <div style={{ fontSize: '1.18rem', fontWeight: 700, color: 'var(--dl-warning)' }}>
                {analytics?.cancellationRatePct ?? summary?.performance?.cancellationRatePct}% ({analytics?.cancelledOrRejectedCount ?? summary?.performance?.cancelledOrRejectedCount ?? 0})
              </div>
            </div>
          </div>
          {analytics && (
            <div style={{ marginTop: '12px', display: 'flex', gap: '10px', flexWrap: 'wrap', fontSize: '0.82rem', color: 'var(--dl-text-muted)' }}>
              <span>Period Earnings: <strong style={{ color: 'var(--dl-text)' }}>{formatCurrency(analytics.totalEarnings)}</strong></span>
              <span>• Avg / Order: <strong style={{ color: 'var(--dl-text)' }}>{formatCurrency(analytics.averageOrderEarning)}</strong></span>
              <span>• Shift Hours: <strong style={{ color: 'var(--dl-text)' }}>{analytics.workedHours} hrs</strong></span>
              {(analytics.platformBreakdown || []).map((pm) => (
                <span key={pm.platform}>
                  • {pm.platform}: <strong>{pm.ordersCount}</strong> ({formatCurrency(pm.earnings)})
                </span>
              ))}
            </div>
          )}
        </section>
      )}

      {/* Quick Navigation Tiles */}
      <section style={{ marginBottom: '22px' }}>
        <h2 className="dl-section-title">Quick Navigation</h2>
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))',
            gap: '10px',
          }}
        >
          {[
            { label: 'Order Queue', icon: ClipboardList, to: '/assignments' },
            { label: 'Live Tracking', icon: Navigation, to: '/tracking' },
            { label: `Wallet (${formatCurrency(summary?.walletBalance)})`, icon: CreditCard, to: '/wallet' },
            { label: `Issues (${summary?.escalatedComplaintsCount ?? 0})`, icon: MessageSquareWarning, to: '/complaints' },
            { label: 'My Shifts', icon: CalendarClock, to: '/shifts' },
            { label: 'Linked Apps', icon: Link2, to: '/accounts' },
            { label: 'My Earnings', icon: Wallet, to: '/earnings' },
            { label: `Alerts (${summary?.unreadNotificationsCount ?? 0})`, icon: Bell, to: '/notifications' },
          ].map((tile) => {
            const Icon = tile.icon;
            return (
              <button
                key={tile.to}
                type="button"
                className="dl-card"
                onClick={() => navigate(tile.to)}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '10px',
                  padding: '13px 14px',
                  textAlign: 'left',
                  fontWeight: 600,
                  fontSize: '0.88rem',
                }}
              >
                <Icon size={18} style={{ color: 'var(--dl-primary)', flexShrink: 0 }} />
                <span>{tile.label}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* Active Deliveries & Incoming Assignments Preview */}
      <div className="dl-grid-2">
        <section>
          <div className="dl-card-header">
            <h2 className="dl-section-title" style={{ margin: 0 }}>Active Delivery</h2>
            <button type="button" className="dl-btn dl-btn-outline dl-btn-sm" onClick={() => navigate('/tracking')}>
              Open Tracking
            </button>
          </div>
          {summary?.activeOrders?.length > 0 ? (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              {summary.activeOrders.map((order) => (
                <OrderCard
                  key={order.id}
                  order={order}
                  onInspect={() => navigate(`/tracking/${order.id}`)}
                  actions={
                    <button
                      type="button"
                      className="dl-btn dl-btn-primary dl-btn-sm"
                      onClick={() => navigate(`/tracking/${order.id}`)}
                    >
                      Continue Journey
                    </button>
                  }
                />
              ))}
            </div>
          ) : (
            <div className="dl-empty-state">
              <CheckCircle2 size={32} style={{ color: 'var(--dl-secondary)' }} />
              <h3>No Active Delivery</h3>
              <p>Accept an incoming assignment to start live pickup and drop-off tracking.</p>
              <button type="button" className="dl-btn dl-btn-primary dl-btn-sm" onClick={() => navigate('/assignments')}>
                View New Assignments
              </button>
            </div>
          )}
        </section>

        <section>
          <div className="dl-card-header">
            <h2 className="dl-section-title" style={{ margin: 0 }}>New Delivery Assignments</h2>
            <button type="button" className="dl-btn dl-btn-outline dl-btn-sm" onClick={() => navigate('/assignments')}>
              View All
            </button>
          </div>
          {summary?.recentAssignments?.length > 0 ? (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              {summary.recentAssignments.slice(0, 2).map((order) => (
                <OrderCard
                  key={order.id}
                  order={order}
                  onInspect={() => navigate('/assignments')}
                  actions={
                    <button
                      type="button"
                      className="dl-btn dl-btn-primary dl-btn-sm"
                      onClick={() => navigate('/assignments')}
                    >
                      Review Order
                    </button>
                  }
                />
              ))}
            </div>
          ) : (
            <div className="dl-empty-state">
              <ClipboardList size={32} style={{ color: 'var(--dl-secondary)' }} />
              <h3>Waiting for Assignments</h3>
              <p>Keep your status ONLINE to receive incoming Zomato, Swiggy, and Amazon orders.</p>
            </div>
          )}
        </section>
      </div>
    </AppLayout>
  );
}
