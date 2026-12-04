import { useEffect, useState, useCallback } from 'react';
import { ArrowDownLeft, ArrowUpRight, Calculator, CreditCard, Download, IndianRupee, Search, Wallet } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import DashboardCard from '../../components/DashboardCard/DashboardCard';
import Loading from '../../components/Loading/Loading';
import PaginationBar from '../../components/PaginationBar/PaginationBar';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatCurrency, formatDateTime, getStatusBadgeClass, downloadBlobFile } from '../../utils/formatters';

export default function WalletPage() {
  const [summary, setSummary] = useState(null);
  const [txPage, setTxPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [txFilters, setTxFilters] = useState({ q: '', from: '', to: '' });
  const [appliedFilters, setAppliedFilters] = useState({ q: '', from: '', to: '' });
  const [problems, setProblems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  // Withdrawal state
  const [withdrawAmount, setWithdrawAmount] = useState('250');
  const [withdrawDest, setWithdrawDest] = useState('UPI / Bank Account •••• 4821');
  const [withdrawing, setWithdrawing] = useState(false);

  // Interactive Issue-Based Salary Calculator state
  const [calcInput, setCalcInput] = useState({
    baseOrderEarnings: 1200,
    beforeTimeCount: 4,
    onTimeCount: 6,
    afterTimeCount: 1,
    tipsAmount: 85,
    selectedProblemIds: [],
  });
  const [calcResult, setCalcResult] = useState(null);
  const [calculating, setCalculating] = useState(false);

  const loadWallet = useCallback(async (page = 0) => {
    setError('');
    try {
      const [sumRes, txRes, probRes] = await Promise.all([
        partnerService.getWalletSummary(),
        partnerService.getWalletTransactions(page, 10, appliedFilters),
        partnerService.getProblemCatalog(),
      ]);
      setSummary(sumRes);
      setTxPage(txRes || { content: [], page: 0, totalPages: 0, totalElements: 0 });
      setProblems(probRes || []);
      if (sumRes?.payoutAccountLabel) {
        setWithdrawDest(sumRes.payoutAccountLabel);
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load partner wallet.'));
    } finally {
      setLoading(false);
    }
  }, [appliedFilters]);

  useEffect(() => {
    loadWallet(0);
  }, [loadWallet]);

  const handleWithdraw = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    const amt = Number(withdrawAmount);
    if (!amt || amt <= 0) {
      setError('Enter a valid withdrawal amount.');
      return;
    }
    setWithdrawing(true);
    try {
      const tx = await partnerService.withdrawFromWallet({
        amount: amt,
        destination: withdrawDest.trim(),
      });
      setMessage(`Withdrawal ${tx.txReference} of ${formatCurrency(tx.amount)} completed.`);
      await loadWallet();
    } catch (err) {
      setError(getErrorMessage(err, 'Withdrawal failed.'));
    } finally {
      setWithdrawing(false);
    }
  };

  const toggleProblem = (id) => {
    setCalcInput((prev) => {
      const exists = prev.selectedProblemIds.includes(id);
      return {
        ...prev,
        selectedProblemIds: exists
          ? prev.selectedProblemIds.filter((x) => x !== id)
          : [...prev.selectedProblemIds, id],
      };
    });
  };

  const handleCalculateSalary = async (e) => {
    e.preventDefault();
    setCalculating(true);
    setError('');
    try {
      const res = await partnerService.calculateSalary(calcInput);
      setCalcResult(res);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not calculate salary.'));
    } finally {
      setCalculating(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Partner Wallet & Salary">
        <Loading label="Loading wallet account and salary ledger..." fullScreen />
      </AppLayout>
    );
  }

  const sb = summary?.salaryBreakdown;
  const impactfulProblems = problems.filter((p) => p.salaryImpactType !== 'NONE');

  return (
    <AppLayout title="Partner Wallet & Salary">
      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}
      {message && (
        <div className="dl-alert dl-alert-success" style={{ marginBottom: '16px' }}>
          {message}
        </div>
      )}

      {/* Balances */}
      <section className="dl-grid-stats" style={{ marginBottom: '18px' }}>
        <DashboardCard
          title="Available Wallet Balance"
          value={formatCurrency(summary?.availableBalance)}
          subtitle={`Pending: ${formatCurrency(summary?.pendingBalance)}`}
          icon={Wallet}
          tone="success"
        />
        <DashboardCard
          title="Total Earned"
          value={formatCurrency(summary?.totalEarned)}
          subtitle="Base + Incentives + Bonuses + Credits"
          icon={IndianRupee}
          tone="primary"
        />
        <DashboardCard
          title="Total Withdrawn"
          value={formatCurrency(summary?.totalWithdrawn)}
          subtitle={summary?.payoutAccountLabel}
          icon={CreditCard}
          tone="secondary"
        />
        <DashboardCard
          title="Issue Deductions"
          value={formatCurrency(summary?.totalDeductions)}
          subtitle={`Before: ${sb?.beforeTimeOrders ?? 0} • On: ${sb?.onTimeOrders ?? 0} • Late: ${sb?.afterTimeOrders ?? 0}`}
          icon={Calculator}
          tone="warning"
        />
      </section>

      <div className="dl-grid-2" style={{ marginBottom: '20px' }}>
        {/* Withdraw Funds */}
        <section className="dl-card">
          <h2 className="dl-card-title" style={{ marginBottom: '12px' }}>Withdraw Funds</h2>
          <form onSubmit={handleWithdraw}>
            <div className="dl-field">
              <label className="dl-label" htmlFor="wd-amount">Amount (₹)</label>
              <input
                id="wd-amount"
                type="number"
                min="1"
                step="0.01"
                className="dl-input"
                value={withdrawAmount}
                onChange={(e) => setWithdrawAmount(e.target.value)}
                required
              />
            </div>
            <div className="dl-field">
              <label className="dl-label" htmlFor="wd-dest">Destination Account / UPI</label>
              <input
                id="wd-dest"
                className="dl-input"
                value={withdrawDest}
                onChange={(e) => setWithdrawDest(e.target.value)}
                required
              />
            </div>
            <button type="submit" className="dl-btn dl-btn-primary dl-btn-block" disabled={withdrawing}>
              {withdrawing ? 'Processing Withdrawal...' : 'Withdraw to Account'}
            </button>
          </form>

          {/* Actual Database Salary Breakdown */}
          {sb && (
            <div
              style={{
                marginTop: '18px',
                padding: '14px',
                background: 'var(--dl-bg-light)',
                borderRadius: '14px',
                fontSize: '0.86rem',
                display: 'flex',
                flexDirection: 'column',
                gap: '6px',
              }}
            >
              <strong style={{ marginBottom: 4 }}>Live Account Salary Breakdown</strong>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span>Base Delivery Pay</span>
                <strong>{formatCurrency(sb.basePay)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span>Distance Incentives</span>
                <strong>+{formatCurrency(sb.incentives)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span>On-Time / Before-Time Bonuses</span>
                <strong>+{formatCurrency(sb.timingBonuses)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span>Customer Tips</span>
                <strong>+{formatCurrency(sb.tips)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--dl-success)' }}>
                <span>Issue Reimbursements</span>
                <strong>+{formatCurrency(sb.issueCredits)}</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--dl-danger)' }}>
                <span>Issue Penalties</span>
                <strong>-{formatCurrency(sb.issuePenalties)}</strong>
              </div>
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  borderTop: '1px solid var(--dl-border)',
                  paddingTop: '8px',
                  fontSize: '1rem',
                }}
              >
                <strong>Net Calculated Salary</strong>
                <strong style={{ color: 'var(--dl-primary-dark)' }}>{formatCurrency(sb.netCalculatedSalary)}</strong>
              </div>
            </div>
          )}
        </section>

        {/* Interactive Issue-Based Salary Calculator */}
        <section className="dl-card">
          <h2 className="dl-card-title" style={{ marginBottom: '6px' }}>Issue-Based Salary Calculator</h2>
          <p style={{ margin: '0 0 12px', fontSize: '0.83rem', color: 'var(--dl-text-muted)' }}>
            Estimate net salary factoring Before-Time (+₹15), On-Time (+₹10), After-Time (-₹10), and resolved problem issues.
          </p>
          <form onSubmit={handleCalculateSalary}>
            <div className="dl-grid-2">
              <div className="dl-field">
                <label className="dl-label" htmlFor="sc-base">Base Earnings (₹)</label>
                <input
                  id="sc-base"
                  type="number"
                  className="dl-input"
                  value={calcInput.baseOrderEarnings}
                  onChange={(e) => setCalcInput((p) => ({ ...p, baseOrderEarnings: Number(e.target.value) }))}
                />
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="sc-tips">Tips (₹)</label>
                <input
                  id="sc-tips"
                  type="number"
                  className="dl-input"
                  value={calcInput.tipsAmount}
                  onChange={(e) => setCalcInput((p) => ({ ...p, tipsAmount: Number(e.target.value) }))}
                />
              </div>
            </div>

            <div className="dl-grid-3">
              <div className="dl-field">
                <label className="dl-label" htmlFor="sc-before">Before-Time</label>
                <input
                  id="sc-before"
                  type="number"
                  min="0"
                  className="dl-input"
                  value={calcInput.beforeTimeCount}
                  onChange={(e) => setCalcInput((p) => ({ ...p, beforeTimeCount: Number(e.target.value) }))}
                />
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="sc-on">On-Time</label>
                <input
                  id="sc-on"
                  type="number"
                  min="0"
                  className="dl-input"
                  value={calcInput.onTimeCount}
                  onChange={(e) => setCalcInput((p) => ({ ...p, onTimeCount: Number(e.target.value) }))}
                />
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="sc-after">After-Time</label>
                <input
                  id="sc-after"
                  type="number"
                  min="0"
                  className="dl-input"
                  value={calcInput.afterTimeCount}
                  onChange={(e) => setCalcInput((p) => ({ ...p, afterTimeCount: Number(e.target.value) }))}
                />
              </div>
            </div>

            <div className="dl-field">
              <span className="dl-label">Select Problem Issues Affecting Salary</span>
              <div
                style={{
                  maxHeight: '150px',
                  overflowY: 'auto',
                  border: '1px solid var(--dl-border)',
                  borderRadius: '12px',
                  padding: '8px 10px',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '6px',
                  fontSize: '0.82rem',
                }}
              >
                {impactfulProblems.map((p) => (
                  <label key={p.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px', cursor: 'pointer' }}>
                    <span style={{ display: 'flex', alignItems: 'center', gap: '7px' }}>
                      <input
                        type="checkbox"
                        checked={calcInput.selectedProblemIds.includes(p.id)}
                        onChange={() => toggleProblem(p.id)}
                      />
                      <span>#{p.problemNumber} {p.name}</span>
                    </span>
                    <span className={p.salaryImpactType === 'PENALTY' ? 'dl-badge dl-badge-danger' : 'dl-badge dl-badge-success'}>
                      {p.salaryImpactType === 'PENALTY' ? '-' : '+'}{formatCurrency(p.defaultImpactAmount)}
                    </span>
                  </label>
                ))}
              </div>
            </div>

            <button type="submit" className="dl-btn dl-btn-secondary dl-btn-block" disabled={calculating}>
              <Calculator size={16} /> {calculating ? 'Calculating...' : 'Calculate Net Salary'}
            </button>
          </form>

          {calcResult && (
            <div className="dl-alert dl-alert-info" style={{ marginTop: '14px', flexDirection: 'column', gap: '4px' }}>
              <strong>Calculated Net Salary: {formatCurrency(calcResult.netSalary)}</strong>
              <span style={{ fontSize: '0.8rem' }}>
                Base {formatCurrency(calcResult.baseOrderEarnings)} • Timing {formatCurrency(calcResult.timingAdjustment)} • Tips {formatCurrency(calcResult.tipsAmount)} • Issue Credits +{formatCurrency(calcResult.issueCredits)} • Penalties -{formatCurrency(calcResult.issuePenalties)}
              </span>
            </div>
          )}
        </section>
      </div>

      {/* Wallet Transaction History */}
      <section className="dl-card">
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px', marginBottom: '14px' }}>
          <h2 className="dl-card-title" style={{ margin: 0 }}>Wallet Transaction History</h2>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setAppliedFilters(txFilters);
            }}
            style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', alignItems: 'center' }}
          >
            <div style={{ position: 'relative' }}>
              <Search size={14} style={{ position: 'absolute', left: 10, top: '50%', transform: 'translateY(-50%)', color: 'var(--dl-text-muted)' }} />
              <input
                type="search"
                aria-label="Search transactions"
                className="dl-input"
                style={{ paddingLeft: '30px', paddingTop: '7px', paddingBottom: '7px', width: '185px' }}
                placeholder="Ref, type, description..."
                value={txFilters.q}
                onChange={(e) => setTxFilters((p) => ({ ...p, q: e.target.value }))}
              />
            </div>
            <input
              type="date"
              aria-label="From date"
              className="dl-input"
              style={{ paddingTop: '6px', paddingBottom: '6px', width: '140px' }}
              value={txFilters.from}
              onChange={(e) => setTxFilters((p) => ({ ...p, from: e.target.value }))}
            />
            <input
              type="date"
              aria-label="To date"
              className="dl-input"
              style={{ paddingTop: '6px', paddingBottom: '6px', width: '140px' }}
              value={txFilters.to}
              onChange={(e) => setTxFilters((p) => ({ ...p, to: e.target.value }))}
            />
            <button type="submit" className="dl-btn dl-btn-secondary dl-btn-sm">
              Filter
            </button>
            <button
              type="button"
              className="dl-btn dl-btn-outline dl-btn-sm"
              onClick={async () => {
                try {
                  const blob = await partnerService.exportWalletCsv(appliedFilters);
                  downloadBlobFile(blob, 'deliverylog-wallet-ledger.csv');
                } catch (err) {
                  setError(getErrorMessage(err, 'Failed to export wallet ledger CSV.'));
                }
              }}
            >
              <Download size={14} /> Export CSV
            </button>
            {(appliedFilters.q || appliedFilters.from || appliedFilters.to) && (
              <button
                type="button"
                className="dl-btn dl-btn-outline dl-btn-sm"
                onClick={() => {
                  const empty = { q: '', from: '', to: '' };
                  setTxFilters(empty);
                  setAppliedFilters(empty);
                }}
              >
                Reset
              </button>
            )}
          </form>
        </div>
        {(txPage.content || []).length === 0 ? (
          <div style={{ fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>No wallet transactions match the selected filters.</div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {txPage.content.map((tx) => {
              const isCredit = tx.direction === 'CREDIT';
              return (
                <div
                  key={tx.id}
                  style={{
                    padding: '12px 14px',
                    borderRadius: '12px',
                    border: '1px solid var(--dl-border)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: '12px',
                    flexWrap: 'wrap',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <div
                      style={{
                        width: 34,
                        height: 34,
                        borderRadius: '10px',
                        background: isCredit ? 'var(--dl-success-bg)' : 'var(--dl-danger-bg)',
                        color: isCredit ? 'var(--dl-success)' : 'var(--dl-danger)',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                      }}
                    >
                      {isCredit ? <ArrowDownLeft size={17} /> : <ArrowUpRight size={17} />}
                    </div>
                    <div>
                      <div style={{ fontWeight: 600, fontSize: '0.9rem' }}>{tx.description}</div>
                      <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>
                        {tx.txReference} • {tx.txType} • {formatDateTime(tx.occurredAt)}
                        {tx.destination ? ` • ${tx.destination}` : ''}
                      </div>
                    </div>
                  </div>

                  <div style={{ textAlign: 'right' }}>
                    <div
                      style={{
                        fontWeight: 700,
                        fontSize: '1rem',
                        color: isCredit ? 'var(--dl-success)' : 'var(--dl-danger)',
                      }}
                    >
                      {isCredit ? '+' : '-'}{formatCurrency(tx.amount)}
                    </div>
                    <div style={{ fontSize: '0.75rem', color: 'var(--dl-text-muted)' }}>
                      Bal: {formatCurrency(tx.balanceAfter)} • <span className={`dl-badge ${getStatusBadgeClass(tx.status)}`}>{tx.status}</span>
                    </div>
                  </div>
                </div>
              );
            })}
            <PaginationBar
              page={txPage.page || 0}
              totalPages={txPage.totalPages || 0}
              totalElements={txPage.totalElements || 0}
              onPageChange={(nextPage) => loadWallet(nextPage)}
              disabled={loading}
            />
          </div>
        )}
      </section>
    </AppLayout>
  );
}
