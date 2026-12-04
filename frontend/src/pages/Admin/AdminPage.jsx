import { useCallback, useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import { CheckCircle2, KeyRound, ShieldAlert, ShieldCheck, Ticket, Users } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import { useAuth } from '../../hooks/useAuth';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatCurrency, formatDateTime, getStatusBadgeClass } from '../../utils/formatters';

export default function AdminPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  const [tab, setTab] = useState('complaints');
  const [complaints, setComplaints] = useState([]);
  const [tickets, setTickets] = useState([]);
  const [partners, setPartners] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [noteInputs, setNoteInputs] = useState({});
  const [ticketStatuses, setTicketStatuses] = useState({});
  const [resetTokens, setResetTokens] = useState({});

  const loadAdminData = useCallback(async () => {
    if (!isAdmin) return;
    setLoading(true);
    setError('');
    try {
      const [compRes, tickRes, partRes] = await Promise.all([
        partnerService.adminGetComplaints('ALL', 'ALL'),
        partnerService.adminGetSupportTickets(),
        partnerService.adminGetPartners(),
      ]);
      setComplaints(compRes || []);
      setTickets(tickRes || []);
      setPartners(partRes || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load admin operations data.'));
    } finally {
      setLoading(false);
    }
  }, [isAdmin]);

  useEffect(() => {
    loadAdminData();
  }, [loadAdminData]);

  if (!isAdmin) {
    return <Navigate to="/dashboard" replace />;
  }

  const runAction = async (id, fn, successText) => {
    setBusyId(id);
    setError('');
    setMessage('');
    try {
      await fn();
      setMessage(successText);
      await loadAdminData();
    } catch (err) {
      setError(getErrorMessage(err, 'Operation failed.'));
    } finally {
      setBusyId(null);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Admin Operations">
        <Loading label="Loading operations console..." fullScreen />
      </AppLayout>
    );
  }

  return (
    <AppLayout title="Admin Operations">
      {message && (
        <div className="dl-alert dl-alert-success" style={{ marginBottom: 14 }}>
          {message}
        </div>
      )}
      {error && (
        <div className="dl-alert dl-alert-danger" role="alert" style={{ marginBottom: 14 }}>
          {error}
        </div>
      )}

      <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', marginBottom: 16 }}>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'complaints' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('complaints')}
        >
          <ShieldAlert size={15} /> Complaints ({complaints.length})
        </button>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'tickets' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('tickets')}
        >
          <Ticket size={15} /> Support Tickets ({tickets.length})
        </button>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'partners' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('partners')}
        >
          <Users size={15} /> Partners ({partners.length})
        </button>
      </div>

      {tab === 'complaints' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          {complaints.length === 0 ? (
            <div className="dl-empty-state">
              <ShieldCheck size={32} />
              <h3>No Complaints Found</h3>
            </div>
          ) : (
            complaints.map((c) => {
              const note = noteInputs[`c_${c.id}`] || '';
              return (
                <div key={c.id} className="dl-card">
                  <div className="dl-card-header" style={{ flexWrap: 'wrap' }}>
                    <div>
                      <strong>{c.complaintNumber}</strong> — {c.problemName}{' '}
                      <span style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
                        ({c.category} • Customer: {c.customerName})
                      </span>
                    </div>
                    <span className={`dl-badge ${getStatusBadgeClass(c.workflowStage)}`}>
                      {c.workflowStage}
                    </span>
                  </div>
                  <p style={{ margin: '0 0 10px', fontSize: '0.86rem' }}>{c.description}</p>
                  <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)', marginBottom: 10 }}>
                    Impact: {c.salaryImpactType} ({formatCurrency(c.salaryImpactAmount)}) • Created {formatDateTime(c.createdAt)}
                  </div>
                  {c.workflowStage !== 'RESOLVED' && (
                    <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', alignItems: 'center' }}>
                      <input
                        className="dl-input"
                        style={{ flex: 1, minWidth: '220px' }}
                        placeholder="Operations analysis / escalation / resolution note..."
                        value={note}
                        onChange={(e) => setNoteInputs((p) => ({ ...p, [`c_${c.id}`]: e.target.value }))}
                      />
                      {c.workflowStage === 'CUSTOMER_RAISED' && (
                        <button
                          type="button"
                          className="dl-btn dl-btn-secondary dl-btn-sm"
                          disabled={busyId === c.id}
                          onClick={() =>
                            runAction(
                              c.id,
                              () =>
                                partnerService.adminAnalyzeComplaint(
                                  c.id,
                                  note.trim() || 'Operations quality review initiated.'
                                ),
                              `Complaint ${c.complaintNumber} moved to COMPANY_ANALYZING.`
                            )
                          }
                        >
                          Analyze
                        </button>
                      )}
                      {(c.workflowStage === 'CUSTOMER_RAISED' || c.workflowStage === 'COMPANY_ANALYZING') && (
                        <button
                          type="button"
                          className="dl-btn dl-btn-primary dl-btn-sm"
                          disabled={busyId === c.id}
                          onClick={() =>
                            runAction(
                              c.id,
                              () =>
                                partnerService.adminEscalateComplaint(c.id, {
                                  authorityName: user.fullName || 'Operations Lead',
                                  authorityNotes:
                                    note.trim() || 'Escalated to assigned partner for customer resolution.',
                                  salaryImpactType: c.salaryImpactType,
                                  salaryImpactAmount: c.salaryImpactAmount,
                                }),
                              `Complaint ${c.complaintNumber} escalated to partner.`
                            )
                          }
                        >
                          Escalate to Partner
                        </button>
                      )}
                      {(c.workflowStage === 'ESCALATED_TO_PARTNER' ||
                        c.workflowStage === 'PARTNER_IN_PROGRESS') && (
                        <button
                          type="button"
                          className="dl-btn dl-btn-success dl-btn-sm"
                          disabled={busyId === c.id}
                          onClick={() =>
                            runAction(
                              c.id,
                              () =>
                                partnerService.adminResolveComplaint(c.id, {
                                  resolutionNotes: note.trim() || 'Verified & penalty waived by Admin.',
                                  waivePenalty: c.salaryImpactType === 'PENALTY',
                                }),
                              `Complaint ${c.complaintNumber} resolved by Admin.`
                            )
                          }
                        >
                          <CheckCircle2 size={14} /> Admin Resolve & Waive Penalty
                        </button>
                      )}
                    </div>
                  )}
                </div>
              );
            })
          )}
        </div>
      )}

      {tab === 'tickets' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          {tickets.map((t) => {
            const targetStatus = ticketStatuses[t.id] || t.status;
            const resNote = noteInputs[`t_${t.id}`] ?? (t.resolutionNotes || '');
            return (
              <div key={t.id} className="dl-card">
                <div className="dl-card-header" style={{ flexWrap: 'wrap' }}>
                  <div>
                    <strong>{t.ticketNumber}</strong> — {t.subject}{' '}
                    <span style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
                      ({t.category} • {t.priority})
                    </span>
                  </div>
                  <span className={`dl-badge ${getStatusBadgeClass(t.status)}`}>{t.status}</span>
                </div>
                <p style={{ margin: '0 0 10px', fontSize: '0.86rem' }}>{t.description}</p>
                <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', alignItems: 'center' }}>
                  <select
                    className="dl-select"
                    style={{ width: '160px' }}
                    value={targetStatus}
                    onChange={(e) => setTicketStatuses((p) => ({ ...p, [t.id]: e.target.value }))}
                  >
                    <option value="OPEN">OPEN</option>
                    <option value="IN_PROGRESS">IN_PROGRESS</option>
                    <option value="RESOLVED">RESOLVED</option>
                    <option value="CLOSED">CLOSED</option>
                  </select>
                  <input
                    className="dl-input"
                    style={{ flex: 1, minWidth: '200px' }}
                    placeholder="Resolution or triage notes..."
                    value={resNote}
                    onChange={(e) => setNoteInputs((p) => ({ ...p, [`t_${t.id}`]: e.target.value }))}
                  />
                  <button
                    type="button"
                    className="dl-btn dl-btn-primary dl-btn-sm"
                    disabled={busyId === `t_${t.id}`}
                    onClick={() =>
                      runAction(
                        `t_${t.id}`,
                        () =>
                          partnerService.adminUpdateSupportTicket(t.id, {
                            status: targetStatus,
                            resolutionNotes: resNote,
                          }),
                        `Support ticket ${t.ticketNumber} updated to ${targetStatus}.`
                      )
                    }
                  >
                    Update Ticket
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {tab === 'partners' && (
        <div className="dl-grid-2">
          {partners.map((p) => {
            const issued = resetTokens[p.userId];
            return (
              <div key={p.partnerId} className="dl-card">
                <div className="dl-card-header">
                  <strong>{p.fullName}</strong>
                  <span className={`dl-badge ${getStatusBadgeClass(p.availabilityStatus)}`}>
                    {p.availabilityStatus}
                  </span>
                </div>
                <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>
                  {p.partnerCode} • {p.role} • {p.email} • ★ {p.rating} ({p.totalCompletedDeliveries} deliveries)
                </div>
                <div style={{ fontSize: '0.84rem', marginTop: 6 }}>
                  {p.city} ({p.deliveryZone}) • {p.vehicleType} ({p.vehicleNumber})
                </div>
                {p.role !== 'ADMIN' && (
                  <div style={{ marginTop: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
                    <button
                      type="button"
                      className="dl-btn dl-btn-outline dl-btn-sm"
                      disabled={busyId === `rt_${p.userId}`}
                      onClick={() =>
                        runAction(
                          `rt_${p.userId}`,
                          async () => {
                            const res = await partnerService.adminIssueResetToken(p.userId);
                            setResetTokens((prev) => ({ ...prev, [p.userId]: res }));
                          },
                          `Single-use password reset token generated for ${p.email}.`
                        )
                      }
                    >
                      <KeyRound size={14} /> Issue Reset Token
                    </button>
                    {issued?.resetToken && (
                      <div className="dl-alert dl-alert-info" style={{ fontSize: '0.78rem', padding: '8px 10px' }}>
                        <div style={{ fontWeight: 700, marginBottom: 4 }}>Reset Token (expires {formatDateTime(issued.expiresAt)}):</div>
                        <code data-testid={`reset-token-${p.userId}`} style={{ wordBreak: 'break-all', userSelect: 'all' }}>
                          {issued.resetToken}
                        </code>
                      </div>
                    )}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </AppLayout>
  );
}
