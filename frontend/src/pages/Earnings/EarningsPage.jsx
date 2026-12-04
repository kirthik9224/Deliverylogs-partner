import { useEffect, useState, useCallback } from 'react';
import { Award, Download, Gift, IndianRupee, PackageCheck, Wallet } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import DashboardCard from '../../components/DashboardCard/DashboardCard';
import EarningsCard from '../../components/EarningsCard/EarningsCard';
import Loading from '../../components/Loading/Loading';
import PaginationBar from '../../components/PaginationBar/PaginationBar';
import { earningsService } from '../../services/earningsService';
import { getErrorMessage } from '../../services/api';
import { formatCurrency, formatDateOnly, getStatusBadgeClass } from '../../utils/formatters';

const RANGES = ['TODAY', 'WEEK', 'MONTH', 'ALL'];

export default function EarningsPage() {
  const [range, setRange] = useState('WEEK');
  const [summary, setSummary] = useState(null);
  const [historyPage, setHistoryPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [payouts, setPayouts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [downloadingCsv, setDownloadingCsv] = useState(false);
  const [error, setError] = useState('');

  const loadEarnings = useCallback(async (page = 0) => {
    setError('');
    try {
      const [sumRes, histRes, payRes] = await Promise.all([
        earningsService.getSummary(range),
        earningsService.getHistory(range, page, 10),
        earningsService.getPayouts(),
      ]);
      setSummary(sumRes);
      setHistoryPage(histRes || { content: [], page: 0, totalPages: 0, totalElements: 0 });
      setPayouts(payRes || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load earnings data.'));
    } finally {
      setLoading(false);
    }
  }, [range]);

  useEffect(() => {
    loadEarnings(0);
  }, [loadEarnings]);

  const handleDownloadCsv = async () => {
    setDownloadingCsv(true);
    setError('');
    try {
      const blob = await earningsService.exportStatementCsv(range);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `deliverylog-earnings-${range.toLowerCase()}.csv`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not download earnings statement.'));
    } finally {
      setDownloadingCsv(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="My Earnings">
        <Loading label="Calculating your earnings & payouts..." fullScreen />
      </AppLayout>
    );
  }

  const chart = summary?.dailyChart || [];
  const maxChart = Math.max(100, ...chart.map((c) => Number(c.amount || 0)));

  return (
    <AppLayout title="My Earnings">
      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      {/* Date Range Filters & Statement Export */}
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px', marginBottom: '16px' }}>
        <h2 className="dl-section-title" style={{ margin: 0 }}>Earnings Overview</h2>
        <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap', alignItems: 'center' }}>
          {RANGES.map((r) => (
            <button
              key={r}
              type="button"
              className={`dl-btn dl-btn-sm ${range === r ? 'dl-btn-primary' : 'dl-btn-outline'}`}
              onClick={() => setRange(r)}
            >
              {r}
            </button>
          ))}
          <button
            type="button"
            className="dl-btn dl-btn-secondary dl-btn-sm"
            onClick={handleDownloadCsv}
            disabled={downloadingCsv}
          >
            <Download size={14} /> {downloadingCsv ? 'Exporting...' : 'Export CSV'}
          </button>
        </div>
      </div>

      {/* KPI Summary Cards */}
      <section className="dl-grid-stats" style={{ marginBottom: '18px' }}>
        <DashboardCard
          title="Today's Earnings"
          value={formatCurrency(summary?.todaysEarnings)}
          icon={IndianRupee}
          tone="success"
        />
        <DashboardCard
          title="Weekly Earnings"
          value={formatCurrency(summary?.weeklyEarnings)}
          icon={Wallet}
          tone="primary"
        />
        <DashboardCard
          title="Monthly Earnings"
          value={formatCurrency(summary?.monthlyEarnings)}
          icon={Award}
          tone="secondary"
        />
        <DashboardCard
          title="Completed Deliveries"
          value={summary?.totalCompletedDeliveries ?? 0}
          subtitle={`Incentives ${formatCurrency(summary?.totalIncentives)} • Bonuses ${formatCurrency(summary?.totalBonuses)}`}
          icon={PackageCheck}
          tone="warning"
        />
      </section>

      {/* 7-Day Earnings Chart + Incentives/Bonuses */}
      <div className="dl-grid-2" style={{ marginBottom: '20px' }}>
        <section className="dl-card">
          <div className="dl-card-header">
            <h3 className="dl-card-title">7-Day Earnings Trend</h3>
            <span style={{ fontSize: '0.78rem', color: 'var(--dl-text-muted)' }}>Daily payout total</span>
          </div>
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: `repeat(${Math.max(chart.length, 1)}, minmax(0, 1fr))`,
              gap: '10px',
              alignItems: 'end',
              height: '190px',
              paddingTop: '16px',
            }}
          >
            {chart.map((point) => {
              const amount = Number(point.amount || 0);
              const pct = Math.max(6, Math.round((amount / maxChart) * 100));
              return (
                <div
                  key={point.label}
                  style={{
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    height: '100%',
                    justifyContent: 'flex-end',
                    gap: '6px',
                  }}
                >
                  <span style={{ fontSize: '0.7rem', fontWeight: 600, color: 'var(--dl-text-muted)' }}>
                    {amount > 0 ? formatCurrency(amount) : '₹0'}
                  </span>
                  <div
                    style={{
                      width: '100%',
                      maxWidth: '38px',
                      height: `${pct}%`,
                      background: amount > 0 ? 'var(--dl-primary)' : 'var(--dl-border)',
                      borderRadius: '8px 8px 4px 4px',
                      transition: 'height 0.25s ease',
                    }}
                    title={`${point.label}: ${formatCurrency(amount)} (${point.deliveries} deliveries)`}
                  />
                  <span style={{ fontSize: '0.76rem', fontWeight: 600 }}>{point.label}</span>
                </div>
              );
            })}
          </div>
        </section>

        <section className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          <h3 className="dl-card-title">Incentives, Bonuses & Payouts</h3>
          <div className="dl-grid-2">
            <div style={{ padding: '12px', borderRadius: '12px', background: 'var(--dl-bg-light)' }}>
              <div style={{ fontSize: '0.78rem', color: 'var(--dl-text-muted)' }}>Incentives ({range})</div>
              <div style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--dl-primary-dark)', marginTop: 4 }}>
                {formatCurrency(summary?.totalIncentives)}
              </div>
            </div>
            <div style={{ padding: '12px', borderRadius: '12px', background: 'var(--dl-bg-light)' }}>
              <div style={{ fontSize: '0.78rem', color: 'var(--dl-text-muted)' }}>Bonuses ({range})</div>
              <div style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--dl-success)', marginTop: 4, display: 'flex', alignItems: 'center', gap: '6px' }}>
                <Gift size={16} /> {formatCurrency(summary?.totalBonuses)}
              </div>
            </div>
          </div>

          <div style={{ fontSize: '0.84rem', fontWeight: 600, marginTop: '4px' }}>Payment & Payout Status</div>
          {payouts.length === 0 ? (
            <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>No payout batches generated yet.</div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
              {payouts.map((p) => (
                <div
                  key={p.id}
                  style={{
                    padding: '10px 12px',
                    borderRadius: '12px',
                    border: '1px solid var(--dl-border)',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: '10px',
                    fontSize: '0.84rem',
                  }}
                >
                  <div>
                    <strong>{p.payoutReference}</strong>
                    <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>
                      {formatDateOnly(p.periodStart)} – {formatDateOnly(p.periodEnd)} • {p.paymentMethod}
                    </div>
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <div style={{ fontWeight: 700 }}>{formatCurrency(p.totalAmount)}</div>
                    <span className={`dl-badge ${getStatusBadgeClass(p.payoutStatus)}`}>{p.payoutStatus}</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Per-Order Earnings History */}
      <section>
        <h2 className="dl-section-title">Per-Order Earnings Breakdown</h2>
        {(historyPage.content || []).length === 0 ? (
          <div className="dl-empty-state">
            <Wallet size={34} style={{ color: 'var(--dl-secondary)' }} />
            <h3>No Earnings Recorded in Selected Range</h3>
            <p>Complete deliveries to see per-order base pay, incentives, and bonuses here.</p>
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {historyPage.content.map((item) => (
              <EarningsCard key={item.id} item={item} />
            ))}
            <PaginationBar
              page={historyPage.page || 0}
              totalPages={historyPage.totalPages || 0}
              totalElements={historyPage.totalElements || 0}
              onPageChange={(nextPage) => loadEarnings(nextPage)}
              disabled={loading}
            />
          </div>
        )}
      </section>
    </AppLayout>
  );
}
