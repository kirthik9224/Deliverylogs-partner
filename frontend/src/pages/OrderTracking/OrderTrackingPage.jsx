import { useEffect, useState, useCallback } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { CheckCircle2, Navigation, Phone, ShieldCheck, Upload, XCircle } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import MapTracker from '../../components/MapTracker/MapTracker';
import Loading from '../../components/Loading/Loading';
import { orderService } from '../../services/orderService';
import { getErrorMessage } from '../../services/api';
import { useAuth } from '../../hooks/useAuth';
import { validateProfilePhotoFile } from '../../utils/validators';
import {
  ORDER_LIFECYCLE_STEPS,
  canCancelOrder,
  formatCurrency,
  formatDateTime,
  formatStatusLabel,
  getNextOrderAction,
  getStatusBadgeClass,
} from '../../utils/formatters';

export default function OrderTrackingPage() {
  const { orderId } = useParams();
  const navigate = useNavigate();
  const { refreshProfile } = useAuth();

  const [activeOrders, setActiveOrders] = useState([]);
  const [tracking, setTracking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [updating, setUpdating] = useState(false);
  const [error, setError] = useState('');

  // Delivery Completion & Active Cancel state
  const [showCompletionModal, setShowCompletionModal] = useState(false);
  const [showCancelModal, setShowCancelModal] = useState(false);
  const [cancelNote, setCancelNote] = useState('');
  const [confirmationCode, setConfirmationCode] = useState('');
  const [recipientName, setRecipientName] = useState('');
  const [proofNotes, setProofNotes] = useState('');
  const [proofImage, setProofImage] = useState('');
  const [completionResult, setCompletionResult] = useState(null);

  const loadTracking = useCallback(async () => {
    setError('');
    try {
      const active = await orderService.getActiveOrders();
      setActiveOrders(active);
      const targetId = orderId || (active[0]?.id ? String(active[0].id) : null);
      if (targetId) {
        const data = await orderService.getTracking(targetId);
        setTracking(data);
        setRecipientName((prev) => prev || data.order?.customerName || '');
      } else {
        setTracking(null);
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load order tracking.'));
    } finally {
      setLoading(false);
    }
  }, [orderId]);

  useEffect(() => {
    loadTracking();
  }, [loadTracking]);

  const handleAdvanceStatus = async () => {
    const order = tracking?.order;
    if (!order) return;
    const nextAction = getNextOrderAction(order.status);
    if (!nextAction) return;

    if (nextAction.targetStatus === 'DELIVERED') {
      setShowCompletionModal(true);
      return;
    }

    setUpdating(true);
    setError('');
    try {
      await orderService.updateStatus(order.id, { targetStatus: nextAction.targetStatus });
      await loadTracking();
    } catch (err) {
      setError(getErrorMessage(err, 'Status transition failed.'));
    } finally {
      setUpdating(false);
    }
  };

  const handleProofFileChange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const check = await validateProfilePhotoFile(file);
    if (!check.valid) {
      setError(check.error);
      e.target.value = '';
      return;
    }
    setError('');
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setProofImage(reader.result);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleCompleteDelivery = async (e) => {
    e.preventDefault();
    const order = tracking?.order;
    if (!order) return;

    if (order.proofRequired && !confirmationCode.trim() && !proofImage && !recipientName.trim()) {
      setError('Please enter customer confirmation code, recipient name, or upload delivery proof.');
      return;
    }

    setUpdating(true);
    setError('');
    try {
      const res = await orderService.updateStatus(order.id, {
        targetStatus: 'DELIVERED',
        customerConfirmationCode: confirmationCode.trim() || 'VERIFIED',
        recipientName: recipientName.trim() || order.customerName,
        proofNotes: proofNotes.trim(),
        imageDataUrl: proofImage || null,
        proofType: proofImage ? 'PHOTO_AND_CONFIRMATION' : 'CUSTOMER_CONFIRMATION',
      });
      setShowCompletionModal(false);
      setCompletionResult(res.completion);
      await refreshProfile();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not complete delivery.'));
    } finally {
      setUpdating(false);
    }
  };

  const handleUpdateLocation = async (payload) => {
    if (!tracking?.order) return;
    setUpdating(true);
    try {
      const updated = await orderService.updateLocation(tracking.order.id, payload);
      setTracking(updated);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to log location point.'));
    } finally {
      setUpdating(false);
    }
  };

  const handleCancelOrder = async (e) => {
    e.preventDefault();
    const order = tracking?.order;
    if (!order) return;
    const trimmed = cancelNote.trim();
    if (trimmed.length < 5) {
      setError('Please enter a cancellation reason (minimum 5 characters).');
      return;
    }

    setUpdating(true);
    setError('');
    try {
      await orderService.updateStatus(order.id, {
        targetStatus: 'CANCELLED',
        note: trimmed,
      });
      setShowCancelModal(false);
      setCancelNote('');
      await Promise.all([loadTracking(), refreshProfile()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to cancel active order.'));
    } finally {
      setUpdating(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Order Tracking">
        <Loading label="Loading active tracking..." fullScreen />
      </AppLayout>
    );
  }

  // Earnings Confirmation Screen after Delivery Completion
  if (completionResult) {
    return (
      <AppLayout title="Delivery Completed">
        <div className="dl-card" style={{ maxWidth: '520px', margin: '16px auto', textAlign: 'center', padding: '30px 24px' }}>
          <div
            style={{
              width: 64,
              height: 64,
              borderRadius: '50%',
              background: 'var(--dl-success-bg)',
              color: 'var(--dl-success)',
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
              marginBottom: '14px',
            }}
          >
            <CheckCircle2 size={36} />
          </div>
          <h2 style={{ margin: '0 0 6px', fontSize: '1.35rem' }}>Earnings Confirmed!</h2>
          <p style={{ margin: '0 0 20px', fontSize: '0.9rem', color: 'var(--dl-text-muted)' }}>
            Order {completionResult.order?.orderCode} delivered at {formatDateTime(completionResult.completedAt)}.
          </p>

          <div
            style={{
              background: 'var(--dl-bg-light)',
              borderRadius: '14px',
              padding: '16px',
              textAlign: 'left',
              display: 'flex',
              flexDirection: 'column',
              gap: '8px',
              marginBottom: '20px',
              fontSize: '0.92rem',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span>Base Delivery Fee</span>
              <strong>{formatCurrency(completionResult.baseAmount)}</strong>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span>Distance Incentive</span>
              <strong>+{formatCurrency(completionResult.incentiveAmount)}</strong>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span>Order Bonus</span>
              <strong>+{formatCurrency(completionResult.bonusAmount)}</strong>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', borderTop: '1px solid var(--dl-border)', paddingTop: '10px', fontSize: '1.08rem', color: 'var(--dl-success)' }}>
              <strong>Total Credited</strong>
              <strong>{formatCurrency(completionResult.totalEarned)}</strong>
            </div>
          </div>

          <button type="button" className="dl-btn dl-btn-primary dl-btn-block" onClick={() => navigate('/dashboard')}>
            Back to Active Status
          </button>
        </div>
      </AppLayout>
    );
  }

  const order = tracking?.order;
  if (!order) {
    return (
      <AppLayout title="Order Tracking">
        <div className="dl-empty-state">
          <Navigation size={38} style={{ color: 'var(--dl-secondary)' }} />
          <h3>No Active Delivery in Progress</h3>
          <p>Accept an assignment from your queue to start live route tracking.</p>
          <button type="button" className="dl-btn dl-btn-primary" onClick={() => navigate('/assignments')}>
            Go to Assignments
          </button>
        </div>
      </AppLayout>
    );
  }

  const nextAction = getNextOrderAction(order.status);
  const currentStepIndex = ORDER_LIFECYCLE_STEPS.indexOf(order.status);

  return (
    <AppLayout title={`Tracking • ${order.orderCode}`}>
      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      {activeOrders.length > 1 && (
        <div style={{ display: 'flex', gap: '8px', marginBottom: '14px', flexWrap: 'wrap' }}>
          {activeOrders.map((ao) => (
            <button
              key={ao.id}
              type="button"
              className={`dl-btn dl-btn-sm ${ao.id === order.id ? 'dl-btn-primary' : 'dl-btn-outline'}`}
              onClick={() => navigate(`/tracking/${ao.id}`)}
            >
              {ao.orderCode}
            </button>
          ))}
        </div>
      )}

      <div className="dl-grid-2">
        <MapTracker
          tracking={tracking}
          onUpdateLocation={handleUpdateLocation}
          updatingLocation={updating}
        />

        <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
          {/* Status Action Panel */}
          <div className="dl-card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
              <div>
                <div style={{ fontSize: '0.78rem', color: 'var(--dl-text-muted)' }}>{order.platform} Order</div>
                <h2 style={{ margin: 0, fontSize: '1.15rem' }}>{order.orderCode}</h2>
              </div>
              <span className={`dl-badge ${getStatusBadgeClass(order.status)}`}>
                {formatStatusLabel(order.status)}
              </span>
            </div>

            {nextAction ? (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                <button
                  type="button"
                  className="dl-btn dl-btn-primary dl-btn-block"
                  disabled={updating}
                  onClick={handleAdvanceStatus}
                >
                  {updating ? 'Updating Status...' : nextAction.label}
                </button>
                {canCancelOrder(order.status) && (
                  <button
                    type="button"
                    className="dl-btn dl-btn-outline dl-btn-sm dl-btn-block"
                    disabled={updating}
                    onClick={() => {
                      setError('');
                      setShowCancelModal(true);
                    }}
                  >
                    <XCircle size={15} /> Cancel Active Order
                  </button>
                )}
              </div>
            ) : (
              <div className="dl-alert dl-alert-success">
                Order is in terminal state: {formatStatusLabel(order.status)}.
              </div>
            )}

            {/* 8-Step State Timeline */}
            <div style={{ marginTop: '16px', display: 'flex', flexDirection: 'column', gap: '8px' }}>
              {ORDER_LIFECYCLE_STEPS.map((step, idx) => {
                const done = idx <= currentStepIndex;
                const current = idx === currentStepIndex;
                return (
                  <div
                    key={step}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: '10px',
                      fontSize: '0.83rem',
                      fontWeight: current ? 700 : done ? 600 : 400,
                      color: done ? 'var(--dl-text)' : 'var(--dl-text-muted)',
                    }}
                  >
                    <span
                      style={{
                        width: 20,
                        height: 20,
                        borderRadius: '50%',
                        background: done ? 'var(--dl-primary)' : 'var(--dl-bg-light)',
                        border: `1px solid ${done ? 'var(--dl-primary)' : 'var(--dl-border)'}`,
                        color: done ? '#FFFFFF' : 'var(--dl-text-muted)',
                        fontSize: '0.7rem',
                        display: 'inline-flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        flexShrink: 0,
                      }}
                    >
                      {idx + 1}
                    </span>
                    <span>{formatStatusLabel(step)}</span>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Order & Customer Details */}
          <div className="dl-card" style={{ fontSize: '0.88rem', display: 'flex', flexDirection: 'column', gap: '8px' }}>
            <h3 className="dl-card-title">Order Information</h3>
            <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <Phone size={14} style={{ color: 'var(--dl-primary)' }} />
              <span><strong>Customer:</strong> {order.customerName} ({order.customerPhone})</span>
            </div>
            <div><strong>Items ({order.itemCount}):</strong> {order.orderItemsSummary}</div>
            <div><strong>Order Value:</strong> {formatCurrency(order.orderValue)} • <strong>Est. Pay:</strong> {formatCurrency(order.estimatedEarnings)}</div>
            {order.customerNotes && (
              <div className="dl-alert dl-alert-info" style={{ padding: '8px 10px', fontSize: '0.82rem' }}>
                Note: {order.customerNotes}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Delivery Completion & Proof Modal (Screen H) */}
      {showCompletionModal && (
        <div className="dl-modal-backdrop" onClick={() => setShowCompletionModal(false)}>
          <div className="dl-modal" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '8px' }}>
              <ShieldCheck size={20} style={{ color: 'var(--dl-success)' }} />
              <h2 style={{ margin: 0, fontSize: '1.12rem' }}>Complete Delivery • {order.orderCode}</h2>
            </div>
            <p style={{ margin: '0 0 14px', fontSize: '0.85rem', color: 'var(--dl-text-muted)' }}>
              Confirm customer handoff and submit delivery proof {order.proofRequired ? '(required for this order)' : '(optional)'}.
            </p>

            <form onSubmit={handleCompleteDelivery}>
              <div className="dl-field">
                <label className="dl-label" htmlFor="proof-recipient">Recipient Name</label>
                <input
                  id="proof-recipient"
                  className="dl-input"
                  value={recipientName}
                  onChange={(e) => setRecipientName(e.target.value)}
                  required
                />
              </div>

              <div className="dl-field">
                <label className="dl-label" htmlFor="proof-code">Customer Confirmation Code / OTP</label>
                <input
                  id="proof-code"
                  className="dl-input"
                  value={confirmationCode}
                  onChange={(e) => setConfirmationCode(e.target.value)}
                  placeholder="e.g., 4829"
                />
              </div>

              <div className="dl-field">
                <label className="dl-label" htmlFor="proof-file">Upload Delivery Proof Photo (optional)</label>
                <label
                  htmlFor="proof-file"
                  className="dl-btn dl-btn-outline"
                  style={{ justifyContent: 'flex-start', fontWeight: 500 }}
                >
                  <Upload size={16} />
                  {proofImage ? 'Photo attached ✓ (tap to replace)' : 'Choose delivery photo...'}
                </label>
                <input
                  id="proof-file"
                  type="file"
                  accept="image/*"
                  onChange={handleProofFileChange}
                  style={{ display: 'none' }}
                />
              </div>

              <div className="dl-field">
                <label className="dl-label" htmlFor="proof-notes">Completion Notes</label>
                <textarea
                  id="proof-notes"
                  className="dl-textarea"
                  rows={2}
                  value={proofNotes}
                  onChange={(e) => setProofNotes(e.target.value)}
                  placeholder="Handed directly to customer at door"
                />
              </div>

              <div style={{ display: 'flex', gap: '8px', justifyContent: 'flex-end' }}>
                <button type="button" className="dl-btn dl-btn-outline" onClick={() => setShowCompletionModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="dl-btn dl-btn-success" disabled={updating}>
                  {updating ? 'Completing...' : 'Confirm & Complete Delivery'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Pre-Dropoff Active Order Cancellation Modal (UX-01) */}
      {showCancelModal && (
        <div className="dl-modal-backdrop" onClick={() => setShowCancelModal(false)}>
          <div className="dl-modal" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '8px' }}>
              <XCircle size={20} style={{ color: 'var(--dl-danger)' }} />
              <h2 style={{ margin: 0, fontSize: '1.12rem' }}>Cancel Active Order • {order.orderCode}</h2>
            </div>
            <p style={{ margin: '0 0 14px', fontSize: '0.85rem', color: 'var(--dl-text-muted)' }}>
              Provide an operational reason to cancel this active delivery before drop-off.
            </p>
            <form onSubmit={handleCancelOrder}>
              <div className="dl-field">
                <label className="dl-label" htmlFor="cancel-reason-note">Cancellation Reason</label>
                <textarea
                  id="cancel-reason-note"
                  className="dl-textarea"
                  rows={3}
                  value={cancelNote}
                  onChange={(e) => setCancelNote(e.target.value)}
                  placeholder="e.g., Merchant closed, customer requested cancel before pickup..."
                  required
                />
              </div>
              <div style={{ display: 'flex', gap: '8px', justifyContent: 'flex-end' }}>
                <button type="button" className="dl-btn dl-btn-outline" onClick={() => setShowCancelModal(false)}>
                  Keep Delivery
                </button>
                <button type="submit" className="dl-btn dl-btn-danger" disabled={updating}>
                  {updating ? 'Cancelling...' : 'Confirm Order Cancellation'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}
