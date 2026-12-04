import { useEffect, useState, useCallback } from 'react';
import { CheckCircle2, MessageSquare, PhoneCall, Plus, Send, ShieldAlert } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import { useAuth } from '../../hooks/useAuth';
import { partnerService } from '../../services/partnerService';
import { orderService } from '../../services/orderService';
import { getErrorMessage } from '../../services/api';
import { formatCurrency, formatDateTime, formatStatusLabel, getStatusBadgeClass } from '../../utils/formatters';

const CATEGORIES = [
  'ALL',
  'Order Issues',
  'Refund Issues',
  'Payment Issues',
  'Earnings Issues',
  'Delivery Issues',
  'Restaurant Issues',
  'Customer Issues',
  'Account Issues',
  'Technical Issues',
  'Penalty Issues',
];

const STAGES = [
  'ALL',
  'CUSTOMER_RAISED',
  'COMPANY_ANALYZING',
  'ESCALATED_TO_PARTNER',
  'PARTNER_IN_PROGRESS',
  'RESOLVED',
];

export default function ComplaintsPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const [problems, setProblems] = useState([]);
  const [complaints, setComplaints] = useState([]);
  const [orders, setOrders] = useState([]);
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [stageFilter, setStageFilter] = useState('ALL');
  const [selectedComplaint, setSelectedComplaint] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  // Customer Raise Modal
  const [showRaiseModal, setShowRaiseModal] = useState(false);
  const [raiseForm, setRaiseForm] = useState({
    orderId: '',
    problemId: '',
    customerName: '',
    orderCondition: 'DELIVERED',
    description: '',
  });

  // Escalation / Analysis inputs
  const [analysisNotes, setAnalysisNotes] = useState('Verified GPS timestamp, merchant packing log, and delivery proof.');
  const [authorityNotes, setAuthorityNotes] = useState('Please contact the customer via Chat or Call to confirm and resolve.');

  // Partner Chat & Call inputs
  const [chatText, setChatText] = useState('');
  const [callSummary, setCallSummary] = useState('');
  const [callDuration, setCallDuration] = useState('90');
  const [resolutionNotes, setResolutionNotes] = useState('');
  const [waivePenalty, setWaivePenalty] = useState(false);

  const loadAll = useCallback(async () => {
    setError('');
    try {
      const [probRes, compRes, histRes] = await Promise.all([
        partnerService.getProblemCatalog(),
        partnerService.getComplaints(stageFilter, categoryFilter),
        orderService.getHistory('ALL', 0, 20, 'ALL'),
      ]);
      setProblems(probRes || []);
      setComplaints(compRes || []);
      setOrders(histRes?.content || []);
      if (probRes?.length > 0 && !raiseForm.problemId) {
        setRaiseForm((p) => ({ ...p, problemId: String(probRes[0].id) }));
      }
      if (selectedComplaint) {
        const refreshed = (compRes || []).find((c) => c.id === selectedComplaint.id);
        setSelectedComplaint(refreshed || (compRes || [])[0] || null);
      } else if (compRes?.length > 0) {
        setSelectedComplaint(compRes[0]);
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load complaints & issues.'));
    } finally {
      setLoading(false);
    }
  }, [stageFilter, categoryFilter]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleCustomerRaise = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const created = await partnerService.raiseCustomerComplaint({
        orderId: raiseForm.orderId ? Number(raiseForm.orderId) : null,
        problemId: Number(raiseForm.problemId),
        customerName: raiseForm.customerName.trim() || null,
        orderCondition: raiseForm.orderCondition,
        description: raiseForm.description.trim(),
      });
      setShowRaiseModal(false);
      setRaiseForm((p) => ({ ...p, description: '', customerName: '' }));
      setMessage(`Customer ticket ${created.complaintNumber} raised (${created.workflowStage}).`);
      await loadAll();
      setSelectedComplaint(created);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not raise customer complaint.'));
    } finally {
      setBusy(false);
    }
  };

  const handleAnalyze = async (id) => {
    setBusy(true);
    setError('');
    try {
      const updated = await partnerService.analyzeComplaint(id, analysisNotes);
      setMessage(`Ticket ${updated.complaintNumber} moved to Company Analysis.`);
      setSelectedComplaint(updated);
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleEscalate = async (id) => {
    setBusy(true);
    setError('');
    try {
      const updated = await partnerService.escalateComplaint(id, {
        authorityName: 'DeliveryLog Operations Authority',
        authorityNotes,
      });
      setMessage(`Ticket ${updated.complaintNumber} escalated to Delivery Partner for Chat/Call resolution.`);
      setSelectedComplaint(updated);
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleSendChat = async (e) => {
    e.preventDefault();
    if (!selectedComplaint || !chatText.trim()) return;
    setBusy(true);
    setError('');
    try {
      const updated = await partnerService.addComplaintMessage(selectedComplaint.id, {
        channelType: 'CHAT',
        senderRole: 'PARTNER',
        messageText: chatText.trim(),
      });
      setChatText('');
      setSelectedComplaint(updated);
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleLogCall = async (e) => {
    e.preventDefault();
    if (!selectedComplaint || !callSummary.trim()) return;
    setBusy(true);
    setError('');
    try {
      const updated = await partnerService.addComplaintMessage(selectedComplaint.id, {
        channelType: 'CALL',
        senderRole: 'PARTNER',
        messageText: callSummary.trim(),
        callDurationSec: Number(callDuration) || 60,
      });
      setCallSummary('');
      setSelectedComplaint(updated);
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleResolve = async (e) => {
    e.preventDefault();
    if (!selectedComplaint || !resolutionNotes.trim()) return;
    setBusy(true);
    setError('');
    try {
      const updated = await partnerService.resolveComplaint(selectedComplaint.id, {
        resolutionNotes: resolutionNotes.trim(),
        waivePenalty,
      });
      setResolutionNotes('');
      setMessage(`Ticket ${updated.complaintNumber} resolved. Wallet & salary breakdown updated.`);
      setSelectedComplaint(updated);
      await loadAll();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Complaints & Issue Resolution">
        <Loading label="Loading complaints and 53-problem catalog..." fullScreen />
      </AppLayout>
    );
  }

  const canPartnerAct =
    selectedComplaint &&
    (selectedComplaint.workflowStage === 'ESCALATED_TO_PARTNER' ||
      selectedComplaint.workflowStage === 'PARTNER_IN_PROGRESS');

  return (
    <AppLayout title="Complaints & Issue Resolution">
      <div className="dl-alert dl-alert-info" style={{ marginBottom: '16px' }}>
        <ShieldAlert size={18} style={{ flexShrink: 0, marginTop: 1 }} />
        <div>
          <strong>Escalation Workflow:</strong> Customer raises a complaint based on order condition → Company analyzes the issue → Company authorities escalate the ticket to the Delivery Partner → Delivery Partner resolves via <strong>Chat</strong> and <strong>Call</strong>.
        </div>
      </div>

      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '14px' }}>
          {error}
        </div>
      )}
      {message && (
        <div className="dl-alert dl-alert-success" style={{ marginBottom: '14px' }}>
          {message}
        </div>
      )}

      {/* Top Controls & Filters */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '10px', flexWrap: 'wrap', marginBottom: '12px' }}>
        <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
          {STAGES.map((st) => (
            <button
              key={st}
              type="button"
              className={`dl-btn dl-btn-sm ${stageFilter === st ? 'dl-btn-primary' : 'dl-btn-outline'}`}
              onClick={() => setStageFilter(st)}
            >
              {formatStatusLabel(st)}
            </button>
          ))}
        </div>
        <button type="button" className="dl-btn dl-btn-primary dl-btn-sm" onClick={() => setShowRaiseModal(true)}>
          <Plus size={15} /> Raise Customer Complaint
        </button>
      </div>

      <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap', marginBottom: '16px' }}>
        {CATEGORIES.map((cat) => (
          <button
            key={cat}
            type="button"
            className={`dl-btn dl-btn-sm ${categoryFilter === cat ? 'dl-btn-secondary' : 'dl-btn-outline'}`}
            onClick={() => setCategoryFilter(cat)}
          >
            {cat}
          </button>
        ))}
      </div>

      <div className="dl-grid-2">
        {/* Ticket Queue */}
        <section style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
          {complaints.length === 0 ? (
            <div className="dl-empty-state">
              <MessageSquare size={34} style={{ color: 'var(--dl-secondary)' }} />
              <h3>No Tickets Match Filters</h3>
              <p>Raise a customer complaint based on an order condition or adjust filters above.</p>
            </div>
          ) : (
            complaints.map((c) => {
              const active = selectedComplaint?.id === c.id;
              return (
                <div
                  key={c.id}
                  className="dl-card"
                  onClick={() => setSelectedComplaint(c)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => e.key === 'Enter' && setSelectedComplaint(c)}
                  style={{
                    cursor: 'pointer',
                    borderColor: active ? 'var(--dl-primary)' : 'var(--dl-border)',
                    background: active ? '#F3F8FC' : 'var(--dl-bg)',
                    display: 'flex',
                    flexDirection: 'column',
                    gap: '6px',
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                    <strong>{c.complaintNumber} • #{c.problemNumber} {c.problemName}</strong>
                    <span className={`dl-badge ${getStatusBadgeClass(c.workflowStage === 'RESOLVED' ? 'RESOLVED' : c.workflowStage === 'ESCALATED_TO_PARTNER' ? 'PENDING' : 'OPEN')}`}>
                      {formatStatusLabel(c.workflowStage)}
                    </span>
                  </div>
                  <div style={{ fontSize: '0.82rem', color: 'var(--dl-text-muted)' }}>
                    {c.category} {c.orderCode ? `• Order ${c.orderCode}` : ''} • Condition: {c.orderCondition}
                  </div>
                  <div style={{ fontSize: '0.84rem' }}>{c.description}</div>
                  {c.salaryImpactType !== 'NONE' && (
                    <div style={{ fontSize: '0.78rem', fontWeight: 600, color: c.salaryImpactType === 'PENALTY' ? 'var(--dl-danger)' : 'var(--dl-success)' }}>
                      Salary Impact: {c.salaryImpactType} ({formatCurrency(c.salaryImpactAmount)})
                    </div>
                  )}
                </div>
              );
            })
          )}
        </section>

        {/* Active Ticket Escalation, Chat & Call Panel */}
        <section className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
          {!selectedComplaint ? (
            <div style={{ color: 'var(--dl-text-muted)', fontSize: '0.9rem' }}>
              Select a complaint ticket to view its analysis stage, chat history, and resolution tools.
            </div>
          ) : (
            <>
              <div style={{ borderBottom: '1px solid var(--dl-border)', paddingBottom: '10px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px' }}>
                  <h2 style={{ margin: 0, fontSize: '1.08rem' }}>
                    {selectedComplaint.complaintNumber} — {selectedComplaint.problemName}
                  </h2>
                  <span className="dl-badge dl-badge-primary">
                    {formatStatusLabel(selectedComplaint.workflowStage)}
                  </span>
                </div>
                <div style={{ fontSize: '0.82rem', color: 'var(--dl-text-muted)', marginTop: 4 }}>
                  Category: {selectedComplaint.category} • Customer: {selectedComplaint.customerName}
                </div>
                {selectedComplaint.companyAnalysisNotes && (
                  <div className="dl-alert dl-alert-info" style={{ marginTop: 8, padding: '8px 10px', fontSize: '0.8rem' }}>
                    <strong>Company Analysis:</strong> {selectedComplaint.companyAnalysisNotes}
                  </div>
                )}
                {selectedComplaint.authorityNotes && (
                  <div className="dl-alert dl-alert-warning" style={{ marginTop: 8, padding: '8px 10px', fontSize: '0.8rem' }}>
                    <strong>Authority Escalation ({selectedComplaint.authorityEscalatedBy}):</strong> {selectedComplaint.authorityNotes}
                  </div>
                )}
              </div>

              {/* Company / Authority Pipeline Actions before Partner Resolution */}
              {(selectedComplaint.workflowStage === 'CUSTOMER_RAISED' || selectedComplaint.workflowStage === 'COMPANY_ANALYZING') && !isAdmin && (
                <div className="dl-alert dl-alert-info">
                  <strong>Operations Review in Progress:</strong> DeliveryLog quality authorities are reviewing this customer issue. Partner chat, call, and resolution unlock once escalated.
                </div>
              )}

              {selectedComplaint.workflowStage === 'CUSTOMER_RAISED' && isAdmin && (
                <div style={{ padding: '12px', background: 'var(--dl-bg-light)', borderRadius: '12px' }}>
                  <div style={{ fontWeight: 600, fontSize: '0.88rem', marginBottom: 6 }}>
                    Step 2: Company Analysis Required (Partner Chat/Call locked until escalated)
                  </div>
                  <input
                    className="dl-input"
                    style={{ marginBottom: 8 }}
                    value={analysisNotes}
                    onChange={(e) => setAnalysisNotes(e.target.value)}
                  />
                  <button
                    type="button"
                    className="dl-btn dl-btn-secondary dl-btn-sm"
                    disabled={busy}
                    onClick={() => handleAnalyze(selectedComplaint.id)}
                  >
                    Run Company Analysis
                  </button>
                </div>
              )}

              {selectedComplaint.workflowStage === 'COMPANY_ANALYZING' && isAdmin && (
                <div style={{ padding: '12px', background: 'var(--dl-bg-light)', borderRadius: '12px' }}>
                  <div style={{ fontWeight: 600, fontSize: '0.88rem', marginBottom: 6 }}>
                    Step 3: Company Authority Escalation onto Delivery Partner
                  </div>
                  <input
                    className="dl-input"
                    style={{ marginBottom: 8 }}
                    value={authorityNotes}
                    onChange={(e) => setAuthorityNotes(e.target.value)}
                  />
                  <button
                    type="button"
                    className="dl-btn dl-btn-primary dl-btn-sm"
                    disabled={busy}
                    onClick={() => handleEscalate(selectedComplaint.id)}
                  >
                    Escalate Ticket to Delivery Partner
                  </button>
                </div>
              )}

              {/* Chat & Call Communication Thread */}
              <div>
                <h3 className="dl-card-title" style={{ marginBottom: 8 }}>Chat & Call Log</h3>
                <div
                  style={{
                    maxHeight: '220px',
                    overflowY: 'auto',
                    display: 'flex',
                    flexDirection: 'column',
                    gap: '8px',
                    padding: '10px',
                    background: 'var(--dl-bg-light)',
                    borderRadius: '12px',
                    border: '1px solid var(--dl-border)',
                  }}
                >
                  {(selectedComplaint.messages || []).map((m) => (
                    <div
                      key={m.id}
                      style={{
                        padding: '8px 10px',
                        borderRadius: '10px',
                        background: m.senderRole === 'PARTNER' ? '#E7F1F9' : '#FFFFFF',
                        border: '1px solid var(--dl-border)',
                        fontSize: '0.82rem',
                      }}
                    >
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 3 }}>
                        <strong>
                          {m.channelType === 'CALL' ? '📞 ' : '💬 '}
                          {m.senderName} ({m.senderRole})
                        </strong>
                        <span style={{ fontSize: '0.72rem', color: 'var(--dl-text-muted)' }}>
                          {formatDateTime(m.sentAt)}
                          {m.callDurationSec ? ` • ${m.callDurationSec}s` : ''}
                        </span>
                      </div>
                      <div>{m.messageText}</div>
                    </div>
                  ))}
                </div>
              </div>

              {/* Partner Chat, Call & Resolution Controls (Only when escalated to partner) */}
              {canPartnerAct && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                  <form onSubmit={handleSendChat} style={{ display: 'flex', gap: '8px' }}>
                    <input
                      className="dl-input"
                      placeholder="Reply to customer / authority via Chat..."
                      value={chatText}
                      onChange={(e) => setChatText(e.target.value)}
                    />
                    <button type="submit" className="dl-btn dl-btn-primary dl-btn-sm" disabled={busy}>
                      <Send size={14} /> Chat
                    </button>
                  </form>

                  <form onSubmit={handleLogCall} style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                    <input
                      className="dl-input"
                      style={{ flex: 1, minWidth: '170px' }}
                      placeholder="Log call outcome with customer/authority..."
                      value={callSummary}
                      onChange={(e) => setCallSummary(e.target.value)}
                    />
                    <input
                      type="number"
                      className="dl-input"
                      style={{ width: '90px' }}
                      value={callDuration}
                      onChange={(e) => setCallDuration(e.target.value)}
                      title="Call duration in seconds"
                    />
                    <button type="submit" className="dl-btn dl-btn-secondary dl-btn-sm" disabled={busy}>
                      <PhoneCall size={14} /> Log Call
                    </button>
                  </form>

                  <form onSubmit={handleResolve} style={{ borderTop: '1px solid var(--dl-border)', paddingTop: '10px', display: 'flex', flexDirection: 'column', gap: '8px' }}>
                    <input
                      className="dl-input"
                      placeholder="Final resolution summary..."
                      value={resolutionNotes}
                      onChange={(e) => setResolutionNotes(e.target.value)}
                      required
                    />
                    {isAdmin && selectedComplaint.salaryImpactType === 'PENALTY' && (
                      <label style={{ display: 'flex', alignItems: 'center', gap: '7px', fontSize: '0.82rem' }}>
                        <input
                          type="checkbox"
                          checked={waivePenalty}
                          onChange={(e) => setWaivePenalty(e.target.checked)}
                        />
                        <span>Admin verified — waive penalty ({formatCurrency(selectedComplaint.salaryImpactAmount)})</span>
                      </label>
                    )}
                    <button type="submit" className="dl-btn dl-btn-success dl-btn-sm" disabled={busy}>
                      <CheckCircle2 size={15} /> Mark Ticket Resolved
                    </button>
                  </form>
                </div>
              )}

              {selectedComplaint.workflowStage === 'RESOLVED' && (
                <div className="dl-alert dl-alert-success">
                  <strong>Resolved:</strong> {selectedComplaint.resolutionNotes}
                </div>
              )}
            </>
          )}
        </section>
      </div>

      {/* Customer Raise Complaint Modal */}
      {showRaiseModal && (
        <div className="dl-modal-backdrop" onClick={() => setShowRaiseModal(false)}>
          <div className="dl-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ margin: '0 0 8px', fontSize: '1.1rem' }}>Raise Customer Complaint</h2>
            <p style={{ margin: '0 0 14px', fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>
              Customers raise tickets based on the received/experienced order condition before company analysis.
            </p>
            <form onSubmit={handleCustomerRaise}>
              <div className="dl-field">
                <label className="dl-label" htmlFor="cmp-order">Order (optional)</label>
                <select
                  id="cmp-order"
                  className="dl-select"
                  value={raiseForm.orderId}
                  onChange={(e) => setRaiseForm((p) => ({ ...p, orderId: e.target.value }))}
                >
                  <option value="">General / Platform Issue</option>
                  {orders.map((o) => (
                    <option key={o.id} value={o.id}>
                      {o.orderCode} ({o.status}) — {o.customerName}
                    </option>
                  ))}
                </select>
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="cmp-problem">Problem Type (53 Catalog Items)</label>
                <select
                  id="cmp-problem"
                  className="dl-select"
                  value={raiseForm.problemId}
                  onChange={(e) => setRaiseForm((p) => ({ ...p, problemId: e.target.value }))}
                  required
                >
                  {problems.map((p) => (
                    <option key={p.id} value={p.id}>
                      #{p.problemNumber} {p.name} [{p.category}]
                    </option>
                  ))}
                </select>
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="cmp-cond">Order Condition Received</label>
                <select
                  id="cmp-cond"
                  className="dl-select"
                  value={raiseForm.orderCondition}
                  onChange={(e) => setRaiseForm((p) => ({ ...p, orderCondition: e.target.value }))}
                >
                  <option value="DELIVERED">Order Received / Delivered</option>
                  <option value="DELIVERED_AFTER_TIME">Delivered After Time</option>
                  <option value="DAMAGED_OR_WRONG">Wrong / Damaged Items</option>
                  <option value="NOT_RECEIVED">Order Not Received</option>
                  <option value="CANCELLED">Cancelled Order</option>
                </select>
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="cmp-desc">Customer Problem Description</label>
                <textarea
                  id="cmp-desc"
                  className="dl-textarea"
                  rows={3}
                  value={raiseForm.description}
                  onChange={(e) => setRaiseForm((p) => ({ ...p, description: e.target.value }))}
                  placeholder="Describe the issue faced by the customer..."
                  required
                />
              </div>
              <div style={{ display: 'flex', gap: '8px', justifyContent: 'flex-end' }}>
                <button type="button" className="dl-btn dl-btn-outline" onClick={() => setShowRaiseModal(false)}>
                  Cancel
                </button>
                <button type="submit" className="dl-btn dl-btn-primary" disabled={busy}>
                  {busy ? 'Submitting...' : 'Submit Customer Complaint'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}
