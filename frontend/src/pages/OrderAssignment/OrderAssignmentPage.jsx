import { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Check, ClipboardList, Phone, X } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import OrderCard from '../../components/OrderCard/OrderCard';
import Loading from '../../components/Loading/Loading';
import { orderService } from '../../services/orderService';
import { getErrorMessage } from '../../services/api';
import { formatCurrency } from '../../utils/formatters';

export default function OrderAssignmentPage() {
  const navigate = useNavigate();

  const [assignments, setAssignments] = useState([]);
  const [reasons, setReasons] = useState([]);
  const [selectedOrder, setSelectedOrder] = useState(null);
  const [rejectModalOrder, setRejectModalOrder] = useState(null);
  const [selectedReasonId, setSelectedReasonId] = useState('');
  const [rejectNotes, setRejectNotes] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const loadData = useCallback(async () => {
    setError('');
    try {
      const [ordersRes, reasonsRes] = await Promise.all([
        orderService.getAssignments(),
        orderService.getRejectionReasons(),
      ]);
      setAssignments(ordersRes);
      setReasons(reasonsRes);
      if (reasonsRes.length > 0 && !selectedReasonId) {
        setSelectedReasonId(String(reasonsRes[0].id));
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load assignments.'));
    } finally {
      setLoading(false);
    }
  }, [selectedReasonId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleAccept = async (orderId) => {
    setSubmitting(true);
    setError('');
    try {
      await orderService.acceptOrder(orderId);
      navigate(`/tracking/${orderId}`);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not accept assignment.'));
      setSubmitting(false);
    }
  };

  const handleConfirmReject = async (e) => {
    e.preventDefault();
    if (!rejectModalOrder || !selectedReasonId) return;
    setSubmitting(true);
    setError('');
    try {
      await orderService.rejectOrder(rejectModalOrder.id, {
        rejectionReasonId: Number(selectedReasonId),
        notes: rejectNotes.trim(),
      });
      setRejectModalOrder(null);
      setRejectNotes('');
      navigate('/dashboard');
    } catch (err) {
      setError(getErrorMessage(err, 'Could not reject assignment.'));
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Order Assignments">
        <Loading label="Loading incoming delivery assignments..." fullScreen />
      </AppLayout>
    );
  }

  return (
    <AppLayout title="Order Assignments">
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '16px', flexWrap: 'wrap', gap: '10px' }}>
        <div>
          <h2 className="dl-section-title" style={{ margin: 0 }}>Incoming Delivery Queue</h2>
          <p style={{ margin: '4px 0 0', fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>
            Inspect order information, distance, and payout before accepting or declining.
          </p>
        </div>
        <button type="button" className="dl-btn dl-btn-outline dl-btn-sm" onClick={loadData}>
          Refresh Queue
        </button>
      </div>

      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      {assignments.length === 0 ? (
        <div className="dl-empty-state">
          <ClipboardList size={38} style={{ color: 'var(--dl-secondary)' }} />
          <h3>No Pending Assignments</h3>
          <p>You have responded to all queued orders. Return to dashboard to wait for the next dispatch.</p>
          <button type="button" className="dl-btn dl-btn-primary" onClick={() => navigate('/dashboard')}>
            Back to Dashboard
          </button>
        </div>
      ) : (
        <div className="dl-grid-2">
          {assignments.map((order) => (
            <OrderCard
              key={order.id}
              order={order}
              onInspect={setSelectedOrder}
              actions={
                <>
                  <button
                    type="button"
                    className="dl-btn dl-btn-danger dl-btn-sm"
                    disabled={submitting}
                    onClick={() => setRejectModalOrder(order)}
                  >
                    <X size={15} /> Reject
                  </button>
                  <button
                    type="button"
                    className="dl-btn dl-btn-primary dl-btn-sm"
                    disabled={submitting}
                    onClick={() => handleAccept(order.id)}
                  >
                    <Check size={15} /> Accept
                  </button>
                </>
              }
            />
          ))}
        </div>
      )}

      {/* Order Information Detail Modal */}
      {selectedOrder && (
        <div className="dl-modal-backdrop" onClick={() => setSelectedOrder(null)}>
          <div className="dl-modal" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
              <h2 style={{ margin: 0, fontSize: '1.1rem' }}>
                Order Information • {selectedOrder.orderCode}
              </h2>
              <button type="button" className="dl-btn dl-btn-outline dl-btn-sm" onClick={() => setSelectedOrder(null)}>
                Close
              </button>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', fontSize: '0.88rem' }}>
              <div><strong>Platform:</strong> {selectedOrder.platform}</div>
              <div><strong>Pickup:</strong> {selectedOrder.pickupName} ({selectedOrder.pickupAddress})</div>
              <div><strong>Drop-off:</strong> {selectedOrder.dropoffAddress}</div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                <Phone size={14} style={{ color: 'var(--dl-primary)' }} />
                <span><strong>Customer:</strong> {selectedOrder.customerName} ({selectedOrder.customerPhone})</span>
              </div>
              <div><strong>Order Items:</strong> {selectedOrder.orderItemsSummary}</div>
              {selectedOrder.customerNotes && (
                <div className="dl-alert dl-alert-info">
                  <strong>Delivery Instructions:</strong> {selectedOrder.customerNotes}
                </div>
              )}
              <div>
                <strong>Estimated Payout:</strong> {formatCurrency(selectedOrder.estimatedEarnings)} •{' '}
                {selectedOrder.estimatedDistanceKm} km • {selectedOrder.estimatedDurationMin} min
              </div>
              <div>
                <strong>Delivery Proof Required:</strong> {selectedOrder.proofRequired ? 'Yes' : 'Optional'}
              </div>
            </div>

            <div style={{ display: 'flex', gap: '10px', marginTop: '18px' }}>
              <button
                type="button"
                className="dl-btn dl-btn-danger"
                style={{ flex: 1 }}
                onClick={() => {
                  const o = selectedOrder;
                  setSelectedOrder(null);
                  setRejectModalOrder(o);
                }}
              >
                Reject
              </button>
              <button
                type="button"
                className="dl-btn dl-btn-primary"
                style={{ flex: 1 }}
                disabled={submitting}
                onClick={() => handleAccept(selectedOrder.id)}
              >
                Accept Order
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Rejection Reason Modal */}
      {rejectModalOrder && (
        <div className="dl-modal-backdrop" onClick={() => setRejectModalOrder(null)}>
          <div className="dl-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ margin: '0 0 6px', fontSize: '1.1rem' }}>
              Select Rejection Reason
            </h2>
            <p style={{ margin: '0 0 14px', fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>
              Order {rejectModalOrder.orderCode} will be marked rejected and you will return to the dashboard.
            </p>
            <form onSubmit={handleConfirmReject}>
              <div className="dl-field">
                <label className="dl-label" htmlFor="reject-reason">Reason</label>
                <select
                  id="reject-reason"
                  className="dl-select"
                  value={selectedReasonId}
                  onChange={(e) => setSelectedReasonId(e.target.value)}
                  required
                >
                  {reasons.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.label}
                    </option>
                  ))}
                </select>
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="reject-notes">Additional Notes (optional)</label>
                <textarea
                  id="reject-notes"
                  className="dl-textarea"
                  rows={3}
                  value={rejectNotes}
                  onChange={(e) => setRejectNotes(e.target.value)}
                  placeholder="Provide context if helpful..."
                />
              </div>
              <div style={{ display: 'flex', gap: '8px', justifyContent: 'flex-end' }}>
                <button type="button" className="dl-btn dl-btn-outline" onClick={() => setRejectModalOrder(null)}>
                  Cancel
                </button>
                <button type="submit" className="dl-btn dl-btn-danger" disabled={submitting}>
                  {submitting ? 'Rejecting...' : 'Confirm Reject'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}
