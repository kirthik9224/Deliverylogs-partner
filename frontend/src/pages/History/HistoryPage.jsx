import { useEffect, useState, useCallback } from 'react';
import { History as HistoryIcon, Search, Star, MessageSquare, Download } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import PaginationBar from '../../components/PaginationBar/PaginationBar';
import { orderService } from '../../services/orderService';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import {
  formatCurrency,
  formatDateTime,
  formatStatusLabel,
  getPlatformMeta,
  getStatusBadgeClass,
  downloadBlobFile,
} from '../../utils/formatters';

const FILTERS = ['ALL', 'DELIVERED', 'REJECTED', 'CANCELLED'];
const TIMING_FILTERS = ['ALL', 'BEFORE_TIME', 'ON_TIME', 'AFTER_TIME'];

export default function HistoryPage() {
  const navigate = useNavigate();
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [timingFilter, setTimingFilter] = useState('ALL');
  const [searchInput, setSearchInput] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [pageData, setPageData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [reviewsSummary, setReviewsSummary] = useState({ averageRating: 5.0, totalReviews: 0, reviews: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Add Review Modal
  const [reviewOrder, setReviewOrder] = useState(null);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [savingReview, setSavingReview] = useState(false);

  const loadHistory = useCallback(async (page = 0) => {
    setError('');
    setLoading(true);
    try {
      const [data, revRes] = await Promise.all([
        orderService.getHistory(statusFilter, page, 10, timingFilter, appliedQuery),
        partnerService.getReviews(),
      ]);
      setPageData(data);
      setReviewsSummary(revRes);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load delivery history.'));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, timingFilter, appliedQuery]);

  useEffect(() => {
    loadHistory(0);
  }, [loadHistory]);

  const handleSaveReview = async (e) => {
    e.preventDefault();
    if (!reviewOrder || !comment.trim()) return;
    setSavingReview(true);
    try {
      await partnerService.submitOrderReview(reviewOrder.id, {
        rating: Number(rating),
        comment: comment.trim(),
      });
      setReviewOrder(null);
      setComment('');
      await loadHistory(pageData.page);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not submit review.'));
    } finally {
      setSavingReview(false);
    }
  };

  const timingBadge = (order) => {
    if (!order.timingStatus) return null;
    const cls =
      order.timingStatus === 'BEFORE_TIME'
        ? 'dl-badge-success'
        : order.timingStatus === 'ON_TIME'
        ? 'dl-badge-primary'
        : 'dl-badge-warning';
    const v = order.timingVarianceMin;
    const suffix = v == null ? '' : v > 0 ? ` (+${v}m early)` : v < 0 ? ` (${Math.abs(v)}m late)` : ' (Exact)';
    return (
      <span className={`dl-badge ${cls}`}>
        {formatStatusLabel(order.timingStatus)}{suffix}
      </span>
    );
  };

  return (
    <AppLayout title="Order History & Reviews">
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px', marginBottom: '10px' }}>
        <h2 className="dl-section-title" style={{ margin: 0 }}>Completed, Timing & Cancelled Deliveries</h2>
        <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
          {FILTERS.map((f) => (
            <button
              key={f}
              type="button"
              className={`dl-btn dl-btn-sm ${statusFilter === f ? 'dl-btn-primary' : 'dl-btn-outline'}`}
              onClick={() => setStatusFilter(f)}
            >
              {f}
            </button>
          ))}
        </div>
      </div>

      {/* Before-Time / On-Time / After-Time Filter Pills & Search */}
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px', marginBottom: '16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '6px', flexWrap: 'wrap' }}>
          <span style={{ fontSize: '0.82rem', fontWeight: 600, color: 'var(--dl-text-muted)', marginRight: 4 }}>
            Delivery Timing:
          </span>
          {TIMING_FILTERS.map((tf) => (
            <button
              key={tf}
              type="button"
              className={`dl-btn dl-btn-sm ${timingFilter === tf ? 'dl-btn-secondary' : 'dl-btn-outline'}`}
              onClick={() => setTimingFilter(tf)}
            >
              {tf === 'ALL' ? 'All Timings' : formatStatusLabel(tf)}
            </button>
          ))}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            setAppliedQuery(searchInput);
          }}
          style={{ display: 'flex', gap: '6px', flexWrap: 'wrap', alignItems: 'center' }}
        >
          <div style={{ position: 'relative' }}>
            <Search size={15} style={{ position: 'absolute', left: 10, top: '50%', transform: 'translateY(-50%)', color: 'var(--dl-text-muted)' }} />
            <input
              type="search"
              aria-label="Search delivery history"
              className="dl-input"
              style={{ paddingLeft: '32px', paddingTop: '7px', paddingBottom: '7px', width: '220px' }}
              placeholder="Order code, pickup, customer..."
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
            />
          </div>
          <button type="submit" className="dl-btn dl-btn-secondary dl-btn-sm">
            Search
          </button>
          <button
            type="button"
            className="dl-btn dl-btn-outline dl-btn-sm"
            onClick={async () => {
              try {
                const blob = await orderService.exportHistoryCsv(statusFilter, appliedQuery);
                downloadBlobFile(blob, `deliverylog-history-${statusFilter.toLowerCase()}.csv`);
              } catch (err) {
                setError(getErrorMessage(err, 'Failed to export order history CSV.'));
              }
            }}
          >
            <Download size={14} /> Export CSV
          </button>
          {appliedQuery && (
            <button
              type="button"
              className="dl-btn dl-btn-outline dl-btn-sm"
              onClick={() => {
                setSearchInput('');
                setAppliedQuery('');
              }}
            >
              Clear
            </button>
          )}
        </form>
      </div>

      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      {loading ? (
        <Loading label="Loading delivery history..." />
      ) : pageData.content.length === 0 ? (
        <div className="dl-empty-state">
          <HistoryIcon size={36} style={{ color: 'var(--dl-secondary)' }} />
          <h3>No Historical Deliveries Found</h3>
          <p>Try clearing filters or complete a delivery to view timing and reviews.</p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', marginBottom: '22px' }}>
          {pageData.content.map((order) => {
            const platform = getPlatformMeta(order.platform);
            return (
              <div
                key={order.id}
                className="dl-card"
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '10px',
                }}
              >
                <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: '12px' }}>
                  <div style={{ display: 'flex', flexDirection: 'column', gap: '4px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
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
                      <strong>{order.orderCode}</strong>
                      <span className={`dl-badge ${getStatusBadgeClass(order.status)}`}>
                        {formatStatusLabel(order.status)}
                      </span>
                      {timingBadge(order)}
                    </div>
                    <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>
                      {order.pickupName} → {order.dropoffAddress}
                    </div>
                    <div style={{ fontSize: '0.78rem', color: 'var(--dl-text-muted)' }}>
                      Completed: {formatDateTime(order.completedAt || order.createdAt)} • {order.estimatedDistanceKm} km
                    </div>
                  </div>

                  <div style={{ textAlign: 'right' }}>
                    <div
                      style={{
                        fontWeight: 700,
                        fontSize: '1.05rem',
                        color: order.status === 'DELIVERED' ? 'var(--dl-success)' : 'var(--dl-text-muted)',
                      }}
                    >
                      {order.status === 'DELIVERED' ? formatCurrency(order.estimatedEarnings) : '₹0'}
                    </div>
                    {Number(order.tipAmount || 0) > 0 && (
                      <div style={{ fontSize: '0.75rem', color: 'var(--dl-primary-dark)' }}>
                        +{formatCurrency(order.tipAmount)} Tip
                      </div>
                    )}
                  </div>
                </div>

                {order.review ? (
                  <div
                    style={{
                      padding: '9px 12px',
                      borderRadius: '10px',
                      background: 'var(--dl-bg-light)',
                      fontSize: '0.83rem',
                      display: 'flex',
                      alignItems: 'center',
                      gap: '8px',
                    }}
                  >
                    <Star size={15} fill="#E59819" color="#E59819" />
                    <span>
                      <strong>{order.review.rating}/5</strong> — &ldquo;{order.review.comment}&rdquo; ({order.review.customerName})
                    </span>
                  </div>
                ) : (
                  order.status === 'DELIVERED' && (
                    <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                      <button
                        type="button"
                        className="dl-btn dl-btn-outline dl-btn-sm"
                        onClick={() => setReviewOrder(order)}
                      >
                        <Star size={14} /> Add Customer Review
                      </button>
                      <button
                        type="button"
                        className="dl-btn dl-btn-outline dl-btn-sm"
                        onClick={() => navigate('/complaints')}
                      >
                        <MessageSquare size={14} /> Complaint / Issue
                      </button>
                    </div>
                  )
                )}
              </div>
            );
          })}
          <PaginationBar
            page={pageData.page || 0}
            totalPages={pageData.totalPages || 0}
            totalElements={pageData.totalElements || 0}
            onPageChange={(nextPage) => loadHistory(nextPage)}
            disabled={loading}
          />
        </div>
      )}

      {/* Audience / Customer Reviews Feed */}
      <section className="dl-card">
        <div className="dl-card-header">
          <h2 className="dl-card-title">Customer & Audience Reviews</h2>
          <span className="dl-badge dl-badge-primary">
            ★ {reviewsSummary.averageRating} ({reviewsSummary.totalReviews} reviews)
          </span>
        </div>
        {reviewsSummary.reviews?.length === 0 ? (
          <div style={{ fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>No customer comments recorded yet.</div>
        ) : (
          <div className="dl-grid-3">
            {reviewsSummary.reviews.map((rev) => (
              <div
                key={rev.id}
                style={{
                  padding: '12px',
                  borderRadius: '12px',
                  background: 'var(--dl-bg-light)',
                  border: '1px solid var(--dl-border)',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '6px',
                  fontSize: '0.84rem',
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <strong>{rev.customerName}</strong>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3, fontWeight: 700 }}>
                    <Star size={14} fill="#E59819" color="#E59819" /> {rev.rating}
                  </span>
                </div>
                <p style={{ margin: 0, color: 'var(--dl-text)', lineHeight: 1.45 }}>&ldquo;{rev.comment}&rdquo;</p>
                <span style={{ fontSize: '0.75rem', color: 'var(--dl-text-muted)' }}>
                  {rev.orderCode} • {rev.platform} • {formatDateTime(rev.reviewedAt)}
                </span>
              </div>
            ))}
          </div>
        )}
      </section>

      {reviewOrder && (
        <div className="dl-modal-backdrop" onClick={() => setReviewOrder(null)}>
          <div className="dl-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ margin: '0 0 8px', fontSize: '1.1rem' }}>
              Customer Review • {reviewOrder.orderCode}
            </h2>
            <form onSubmit={handleSaveReview}>
              <div className="dl-field">
                <label className="dl-label" htmlFor="rev-rating">Rating (1-5)</label>
                <select
                  id="rev-rating"
                  className="dl-select"
                  value={rating}
                  onChange={(e) => setRating(e.target.value)}
                >
                  <option value="5">5 - Excellent</option>
                  <option value="4">4 - Good</option>
                  <option value="3">3 - Average</option>
                  <option value="2">2 - Below Expectations</option>
                  <option value="1">1 - Poor</option>
                </select>
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="rev-comment">Customer Comment</label>
                <textarea
                  id="rev-comment"
                  className="dl-textarea"
                  rows={3}
                  value={comment}
                  onChange={(e) => setComment(e.target.value)}
                  placeholder="Share customer feedback on delivery speed and service..."
                  required
                />
              </div>
              <div style={{ display: 'flex', gap: '8px', justifyContent: 'flex-end' }}>
                <button type="button" className="dl-btn dl-btn-outline" onClick={() => setReviewOrder(null)}>
                  Cancel
                </button>
                <button type="submit" className="dl-btn dl-btn-primary" disabled={savingReview}>
                  {savingReview ? 'Saving...' : 'Save Review'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}
