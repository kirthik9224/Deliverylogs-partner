import { useCallback, useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import {
  Activity,
  BarChart3,
  CalendarClock,
  CheckCircle2,
  ClipboardList,
  Clock,
  Download,
  IndianRupee,
  KeyRound,
  Plus,
  Search,
  ShieldAlert,
  ShieldCheck,
  Ticket,
  UserCheck,
  UserX,
  Users,
} from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import DashboardCard from '../../components/DashboardCard/DashboardCard';
import Loading from '../../components/Loading/Loading';
import PaginationBar from '../../components/PaginationBar/PaginationBar';
import { useAuth } from '../../hooks/useAuth';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import {
  downloadBlobFile,
  formatCurrency,
  formatDateTime,
  getStatusBadgeClass,
} from '../../utils/formatters';

function defaultAdminShift() {
  const start = new Date(Date.now() + 2 * 3600 * 1000);
  const end = new Date(start.getTime() + 4 * 3600 * 1000);
  const toLocal = (d) => new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  return { partnerId: '', shiftTitle: 'Operations Peak Slot', scheduledStart: toLocal(start), scheduledEnd: toLocal(end), notes: '' };
}

function defaultPayoutForm() {
  const today = new Date();
  const weekAgo = new Date(today.getTime() - 6 * 86400000);
  return {
    partnerId: '',
    periodStart: weekAgo.toISOString().slice(0, 10),
    periodEnd: today.toISOString().slice(0, 10),
    totalAmount: 500,
    paymentMethod: 'UPI / Bank Transfer',
  };
}

export default function AdminPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  const [tab, setTab] = useState('overview');
  const [overview, setOverview] = useState(null);
  const [ordersPage, setOrdersPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [orderStatus, setOrderStatus] = useState('ALL');
  const [orderQuery, setOrderQuery] = useState('');
  const [assignPartnerMap, setAssignPartnerMap] = useState({});
  const [createOrderForm, setCreateOrderForm] = useState({
    platform: 'ZOMATO',
    pickupName: '',
    pickupAddress: '',
    dropoffAddress: '',
    customerName: '',
    customerPhone: '9876501122',
    orderItemsSummary: '1x Combo Meal',
    itemCount: 1,
    orderValue: 320,
    estimatedDistanceKm: 3.5,
    estimatedDurationMin: 25,
    estimatedEarnings: 65,
    assignPartnerId: '',
  });

  const [complaints, setComplaints] = useState([]);
  const [tickets, setTickets] = useState([]);
  const [partnersPage, setPartnersPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [partnerQuery, setPartnerQuery] = useState('');
  const [allPartners, setAllPartners] = useState([]);

  const [shiftsPage, setShiftsPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [shiftForm, setShiftForm] = useState(() => defaultAdminShift());

  const [attendancePage, setAttendancePage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [attendanceAdherence, setAttendanceAdherence] = useState('ALL');
  const [attendanceQuery, setAttendanceQuery] = useState('');

  const [payoutsPage, setPayoutsPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [payoutStatusFilter, setPayoutStatusFilter] = useState('ALL');
  const [payoutForm, setPayoutForm] = useState(() => defaultPayoutForm());

  const [analyticsPeriod, setAnalyticsPeriod] = useState('WEEKLY');
  const [analytics, setAnalytics] = useState(null);
  const [auditPage, setAuditPage] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });

  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [noteInputs, setNoteInputs] = useState({});
  const [ticketStatuses, setTicketStatuses] = useState({});
  const [resetTokens, setResetTokens] = useState({});

  const loadAdminData = useCallback(async () => {
    if (!isAdmin) return;
    setError('');
    try {
      const results = await Promise.allSettled([
        partnerService.adminGetOverview(),
        partnerService.adminGetOrders(orderStatus, orderQuery, 0, 10),
        partnerService.adminGetComplaints('ALL', 'ALL'),
        partnerService.adminGetSupportTickets(),
        partnerService.adminGetPartners(),
        partnerService.adminSearchPartners(partnerQuery, 0, 12),
        partnerService.adminGetShifts(0, 12),
        partnerService.adminGetAttendance(attendanceAdherence, attendanceQuery, 0, 12),
        partnerService.adminGetPayouts(payoutStatusFilter, 0, 12),
        partnerService.adminGetAnalytics(analyticsPeriod),
        partnerService.adminGetAuditLogs(0, 12),
      ]);
      const val = (idx, fallback) => (results[idx].status === 'fulfilled' ? results[idx].value : fallback);
      const firstErr = results.find((r) => r.status === 'rejected');
      if (firstErr) {
        setError(getErrorMessage(firstErr.reason, 'Some admin operations data failed to load.'));
      }
      setOverview(val(0, null));
      setOrdersPage(val(1, null) || { content: [], page: 0, totalPages: 0, totalElements: 0 });
      setComplaints(val(2, []) || []);
      setTickets(val(3, []) || []);
      setAllPartners(val(4, []) || []);
      setPartnersPage(val(5, null) || { content: [], page: 0, totalPages: 0, totalElements: 0 });
      setShiftsPage(val(6, null) || { content: [], page: 0, totalPages: 0, totalElements: 0 });
      setAttendancePage(val(7, null) || { content: [], page: 0, totalPages: 0, totalElements: 0 });
      setPayoutsPage(val(8, null) || { content: [], page: 0, totalPages: 0, totalElements: 0 });
      setAnalytics(val(9, null));
      setAuditPage(val(10, null) || { content: [], page: 0, totalPages: 0, totalElements: 0 });
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load admin operations data.'));
    } finally {
      setLoading(false);
    }
  }, [isAdmin, orderStatus, orderQuery, partnerQuery, attendanceAdherence, attendanceQuery, payoutStatusFilter, analyticsPeriod]);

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

  const activeAssignablePartners = (allPartners || []).filter((p) => p.role !== 'ADMIN');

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
          className={`dl-btn dl-btn-sm ${tab === 'overview' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('overview')}
        >
          <BarChart3 size={15} /> Overview
        </button>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'orders' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('orders')}
        >
          <ClipboardList size={15} /> Orders & Dispatch ({ordersPage.totalElements || 0})
        </button>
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
          <Users size={15} /> Partners ({partnersPage.totalElements || allPartners.length})
        </button>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'shifts' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('shifts')}
        >
          <CalendarClock size={15} /> Shifts ({shiftsPage.totalElements || 0})
        </button>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'attendance' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('attendance')}
        >
          <Clock size={15} /> Attendance ({attendancePage.totalElements || 0})
        </button>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'payouts' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('payouts')}
        >
          <IndianRupee size={15} /> Payouts ({payoutsPage.totalElements || 0})
        </button>
        <button
          type="button"
          className={`dl-btn dl-btn-sm ${tab === 'audit' ? 'dl-btn-primary' : 'dl-btn-outline'}`}
          onClick={() => setTab('audit')}
        >
          <Activity size={15} /> Analytics & Audit
        </button>
      </div>

      {/* TAB 1: FLEET OVERVIEW */}
      {tab === 'overview' && overview && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <div className="dl-grid-stats">
            <DashboardCard title="Total Partners" value={overview.totalPartners} subtitle={`${overview.onlinePartners} online · ${overview.onDeliveryPartners} on delivery`} icon={Users} tone="primary" onClick={() => setTab('partners')} />
            <DashboardCard title="Pending / Active Orders" value={`${overview.pendingAssignments} / ${overview.activeOrders}`} subtitle={`${overview.deliveredOrdersTotal} total delivered`} icon={ClipboardList} tone="warning" onClick={() => setTab('orders')} />
            <DashboardCard title="Open Escalations" value={overview.escalatedComplaints} subtitle={`${overview.openSupportTickets} open support tickets`} icon={ShieldAlert} tone="danger" onClick={() => setTab('complaints')} />
            <DashboardCard title="Today's Fleet Earnings" value={formatCurrency(overview.todaysFleetEarnings)} subtitle="Settled deliveries today" icon={BarChart3} tone="success" onClick={() => setTab('audit')} />
          </div>
        </div>
      )}

      {/* TAB 2: ORDERS & DISPATCH */}
      {tab === 'orders' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <form
            className="dl-card"
            onSubmit={(e) => {
              e.preventDefault();
              runAction(
                'create_order',
                async () => {
                  await partnerService.adminCreateOrder({
                    ...createOrderForm,
                    itemCount: Number(createOrderForm.itemCount),
                    orderValue: Number(createOrderForm.orderValue),
                    estimatedDistanceKm: Number(createOrderForm.estimatedDistanceKm),
                    estimatedDurationMin: Number(createOrderForm.estimatedDurationMin),
                    estimatedEarnings: Number(createOrderForm.estimatedEarnings),
                    assignPartnerId: createOrderForm.assignPartnerId ? Number(createOrderForm.assignPartnerId) : null,
                  });
                  setCreateOrderForm((p) => ({ ...p, pickupName: '', pickupAddress: '', dropoffAddress: '', customerName: '' }));
                },
                'Operational order created.'
              );
            }}
          >
            <h3 className="dl-card-title" style={{ marginBottom: 10 }}>
              <Plus size={15} style={{ verticalAlign: 'middle' }} /> Create & Dispatch Order
            </h3>
            <div className="dl-grid-3" style={{ gap: 10 }}>
              <select
                className="dl-select"
                value={createOrderForm.platform}
                onChange={(e) => setCreateOrderForm((p) => ({ ...p, platform: e.target.value }))}
              >
                <option value="ZOMATO">ZOMATO</option>
                <option value="SWIGGY">SWIGGY</option>
                <option value="AMAZON">AMAZON</option>
              </select>
              <input
                className="dl-input"
                placeholder="Pickup merchant name"
                value={createOrderForm.pickupName}
                onChange={(e) => setCreateOrderForm((p) => ({ ...p, pickupName: e.target.value }))}
                required
              />
              <input
                className="dl-input"
                placeholder="Pickup address"
                value={createOrderForm.pickupAddress}
                onChange={(e) => setCreateOrderForm((p) => ({ ...p, pickupAddress: e.target.value }))}
                required
              />
              <input
                className="dl-input"
                placeholder="Drop-off address"
                value={createOrderForm.dropoffAddress}
                onChange={(e) => setCreateOrderForm((p) => ({ ...p, dropoffAddress: e.target.value }))}
                required
              />
              <input
                className="dl-input"
                placeholder="Customer name"
                value={createOrderForm.customerName}
                onChange={(e) => setCreateOrderForm((p) => ({ ...p, customerName: e.target.value }))}
                required
              />
              <select
                className="dl-select"
                value={createOrderForm.assignPartnerId}
                onChange={(e) => setCreateOrderForm((p) => ({ ...p, assignPartnerId: e.target.value }))}
              >
                <option value="">Assign later...</option>
                {activeAssignablePartners.map((p) => (
                  <option key={p.partnerId} value={p.partnerId}>
                    {p.fullName} ({p.partnerCode})
                  </option>
                ))}
              </select>
            </div>
            <div style={{ marginTop: 10 }}>
              <button type="submit" className="dl-btn dl-btn-primary dl-btn-sm" disabled={busyId === 'create_order'}>
                Create Order
              </button>
            </div>
          </form>

          <div className="dl-card">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
              <select className="dl-select" style={{ width: 170 }} value={orderStatus} onChange={(e) => setOrderStatus(e.target.value)}>
                <option value="ALL">All Statuses</option>
                <option value="ASSIGNED">ASSIGNED</option>
                <option value="ACCEPTED">ACCEPTED</option>
                <option value="IN_TRANSIT">IN_TRANSIT</option>
                <option value="DELIVERED">DELIVERED</option>
                <option value="CANCELLED">CANCELLED</option>
              </select>
              <input
                className="dl-input"
                style={{ flex: 1, minWidth: 200 }}
                placeholder="Search order code, pickup, customer..."
                value={orderQuery}
                onChange={(e) => setOrderQuery(e.target.value)}
              />
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {(ordersPage.content || []).map((o) => {
                const targetPartnerId = assignPartnerMap[o.id] ?? (o.assignedPartnerId ? String(o.assignedPartnerId) : '');
                const canAssign = o.status !== 'DELIVERED' && o.status !== 'CANCELLED' && o.status !== 'REJECTED';
                return (
                  <div key={o.id} style={{ padding: 12, borderRadius: 12, border: '1px solid var(--dl-border)', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
                    <div>
                      <strong>{o.orderCode}</strong> ({o.platform}) — {o.pickupName} → {o.customerName}
                      <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)', marginTop: 4 }}>
                        Est: {formatCurrency(o.estimatedEarnings)} · Assigned: {o.assignedPartnerName || 'Unassigned'} · {formatDateTime(o.createdAt)}
                      </div>
                    </div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                      <span className={`dl-badge ${getStatusBadgeClass(o.status)}`}>{o.status}</span>
                      {canAssign && (
                        <>
                          <select
                            className="dl-select"
                            style={{ width: 190 }}
                            value={targetPartnerId}
                            onChange={(e) => setAssignPartnerMap((p) => ({ ...p, [o.id]: e.target.value }))}
                          >
                            <option value="">Select partner...</option>
                            {activeAssignablePartners.map((p) => (
                              <option key={p.partnerId} value={p.partnerId}>
                                {p.fullName} ({p.partnerCode})
                              </option>
                            ))}
                          </select>
                          <button
                            type="button"
                            className="dl-btn dl-btn-secondary dl-btn-sm"
                            disabled={!targetPartnerId || busyId === `ord_${o.id}`}
                            onClick={() =>
                              runAction(
                                `ord_${o.id}`,
                                () => partnerService.adminAssignOrder(o.id, { partnerId: Number(targetPartnerId) }),
                                `Order ${o.orderCode} dispatched.`
                              )
                            }
                          >
                            Dispatch
                          </button>
                        </>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
            <PaginationBar
              page={ordersPage.page || 0}
              totalPages={ordersPage.totalPages || 0}
              totalElements={ordersPage.totalElements || 0}
              onPageChange={(nextPage) =>
                partnerService.adminGetOrders(orderStatus, orderQuery, nextPage, 10).then(setOrdersPage)
              }
            />
          </div>
        </div>
      )}

      {/* TAB 3: COMPLAINTS */}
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

      {/* TAB 4: SUPPORT TICKETS */}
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

      {/* TAB 5: PARTNERS */}
      {tab === 'partners' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div className="dl-card" style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <Search size={15} style={{ color: 'var(--dl-text-muted)' }} />
            <input
              type="search"
              className="dl-input"
              placeholder="Search partners by name, code, email, or city..."
              value={partnerQuery}
              onChange={(e) => setPartnerQuery(e.target.value)}
            />
          </div>

          <div className="dl-grid-2">
            {(partnersPage.content || []).map((p) => {
              const issued = resetTokens[p.userId];
              return (
                <div key={p.partnerId} className="dl-card">
                  <div className="dl-card-header">
                    <strong>{p.fullName}</strong>
                    <div style={{ display: 'flex', gap: 6 }}>
                      <span className={`dl-badge ${p.active ? 'dl-badge-success' : 'dl-badge-danger'}`}>
                        {p.active ? 'ACTIVE' : 'SUSPENDED'}
                      </span>
                      <span className={`dl-badge ${getStatusBadgeClass(p.availabilityStatus)}`}>
                        {p.availabilityStatus}
                      </span>
                    </div>
                  </div>
                  <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>
                    {p.partnerCode} • {p.role} • {p.email} • ★ {p.rating} ({p.totalCompletedDeliveries} deliveries)
                  </div>
                  <div style={{ fontSize: '0.84rem', marginTop: 6 }}>
                    {p.city} ({p.deliveryZone}) • {p.vehicleType} ({p.vehicleNumber})
                  </div>
                  {p.role !== 'ADMIN' && (
                    <div style={{ marginTop: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
                      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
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
                        <button
                          type="button"
                          className={`dl-btn dl-btn-sm ${p.active ? 'dl-btn-danger' : 'dl-btn-success'}`}
                          disabled={busyId === `st_${p.partnerId}`}
                          onClick={() =>
                            runAction(
                              `st_${p.partnerId}`,
                              () =>
                                partnerService.adminUpdatePartnerStatus(p.partnerId, {
                                  active: !p.active,
                                  reason: !p.active ? 'Reactivated by Admin' : 'Suspended by Admin',
                                }),
                              `Partner ${p.partnerCode} ${p.active ? 'suspended' : 'activated'}.`
                            )
                          }
                        >
                          {p.active ? <UserX size={14} /> : <UserCheck size={14} />}
                          {p.active ? 'Suspend Account' : 'Activate Account'}
                        </button>
                      </div>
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
          <PaginationBar
            page={partnersPage.page || 0}
            totalPages={partnersPage.totalPages || 0}
            totalElements={partnersPage.totalElements || 0}
            onPageChange={(nextPage) =>
              partnerService.adminSearchPartners(partnerQuery, nextPage, 12).then(setPartnersPage)
            }
          />
        </div>
      )}

      {/* TAB 6: FLEET SHIFTS ROSTER */}
      {tab === 'shifts' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <form
            className="dl-card"
            onSubmit={(e) => {
              e.preventDefault();
              runAction(
                'admin_shift',
                async () => {
                  await partnerService.adminCreateShift({
                    partnerId: Number(shiftForm.partnerId),
                    shiftTitle: shiftForm.shiftTitle.trim(),
                    scheduledStart: `${shiftForm.scheduledStart}:00`,
                    scheduledEnd: `${shiftForm.scheduledEnd}:00`,
                    notes: shiftForm.notes.trim(),
                  });
                  setShiftForm(defaultAdminShift());
                },
                'Shift assigned to partner.'
              );
            }}
          >
            <h3 className="dl-card-title" style={{ marginBottom: 10 }}>Assign Partner Shift</h3>
            <div className="dl-grid-2" style={{ gap: 10 }}>
              <select
                className="dl-select"
                value={shiftForm.partnerId}
                onChange={(e) => setShiftForm((p) => ({ ...p, partnerId: e.target.value }))}
                required
              >
                <option value="">Select partner...</option>
                {activeAssignablePartners.map((p) => (
                  <option key={p.partnerId} value={p.partnerId}>
                    {p.fullName} ({p.partnerCode})
                  </option>
                ))}
              </select>
              <input
                className="dl-input"
                placeholder="Shift title"
                value={shiftForm.shiftTitle}
                onChange={(e) => setShiftForm((p) => ({ ...p, shiftTitle: e.target.value }))}
                required
              />
              <input
                type="datetime-local"
                className="dl-input"
                value={shiftForm.scheduledStart}
                onChange={(e) => setShiftForm((p) => ({ ...p, scheduledStart: e.target.value }))}
                required
              />
              <input
                type="datetime-local"
                className="dl-input"
                value={shiftForm.scheduledEnd}
                onChange={(e) => setShiftForm((p) => ({ ...p, scheduledEnd: e.target.value }))}
                required
              />
            </div>
            <div style={{ marginTop: 10 }}>
              <button type="submit" className="dl-btn dl-btn-primary dl-btn-sm" disabled={busyId === 'admin_shift'}>
                Schedule Shift
              </button>
            </div>
          </form>

          <div className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {(shiftsPage.content || []).map((s) => (
              <div key={s.id} style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
                <div>
                  <strong>{s.shiftTitle}</strong> — {s.partnerName} ({s.partnerCode})
                  <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
                    {formatDateTime(s.scheduledStart)} → {formatDateTime(s.scheduledEnd)}
                  </div>
                </div>
                <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                  <span className={`dl-badge ${getStatusBadgeClass(s.status)}`}>{s.status}</span>
                  {s.status === 'SCHEDULED' && (
                    <button
                      type="button"
                      className="dl-btn dl-btn-danger dl-btn-sm"
                      disabled={busyId === `cs_${s.id}`}
                      onClick={() =>
                        runAction(
                          `cs_${s.id}`,
                          () => partnerService.adminCancelShift(s.id),
                          `Shift "${s.shiftTitle}" cancelled.`
                        )
                      }
                    >
                      Cancel
                    </button>
                  )}
                </div>
              </div>
            ))}
            <PaginationBar
              page={shiftsPage.page || 0}
              totalPages={shiftsPage.totalPages || 0}
              totalElements={shiftsPage.totalElements || 0}
              onPageChange={(nextPage) => partnerService.adminGetShifts(nextPage, 12).then(setShiftsPage)}
            />
          </div>
        </div>
      )}

      {/* TAB: FLEET ATTENDANCE (ADM-01) */}
      {tab === 'attendance' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div className="dl-card" style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
            <div style={{ position: 'relative', flex: '1 1 220px' }}>
              <Search size={14} style={{ position: 'absolute', left: 10, top: '50%', transform: 'translateY(-50%)', color: 'var(--dl-text-muted)' }} />
              <input
                type="search"
                aria-label="Search attendance by partner"
                className="dl-input"
                style={{ paddingLeft: 30 }}
                placeholder="Search partner name or code..."
                value={attendanceQuery}
                onChange={(e) => setAttendanceQuery(e.target.value)}
              />
            </div>
            {['ALL', 'ON_TIME', 'LATE'].map((st) => (
              <button
                key={st}
                type="button"
                className={`dl-btn dl-btn-sm ${attendanceAdherence === st ? 'dl-btn-primary' : 'dl-btn-outline'}`}
                onClick={() => setAttendanceAdherence(st)}
              >
                {st}
              </button>
            ))}
          </div>

          <div className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <h3 className="dl-card-title" style={{ margin: 0 }}>Fleet Daily Attendance</h3>
            {(attendancePage.content || []).length === 0 ? (
              <div style={{ fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>No attendance records match the current filter.</div>
            ) : (
              attendancePage.content.map((a) => (
                <div key={a.id} style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
                  <div>
                    <strong>{a.partnerName}</strong> ({a.partnerCode}) · {a.attendanceDate}
                    <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
                      In: {formatDateTime(a.checkInAt)} · Out: {a.checkOutAt ? formatDateTime(a.checkOutAt) : 'Active'}
                      {a.shiftTitle ? ` · Shift: ${a.shiftTitle}` : ''}
                    </div>
                  </div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <span style={{ fontSize: '0.82rem', fontWeight: 600 }}>{a.workedMinutes || 0} min</span>
                    <span className={`dl-badge ${a.adherenceStatus === 'LATE' ? 'dl-badge-warning' : 'dl-badge-success'}`}>
                      {a.adherenceStatus}
                    </span>
                  </div>
                </div>
              ))
            )}
            <PaginationBar
              page={attendancePage.page || 0}
              totalPages={attendancePage.totalPages || 0}
              totalElements={attendancePage.totalElements || 0}
              onPageChange={(nextPage) =>
                partnerService.adminGetAttendance(attendanceAdherence, attendanceQuery, nextPage, 12).then(setAttendancePage)
              }
            />
          </div>
        </div>
      )}

      {/* TAB: PAYOUT BATCH SETTLEMENT (V3) */}
      {tab === 'payouts' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <form
            className="dl-card"
            onSubmit={(e) => {
              e.preventDefault();
              runAction(
                'create_payout',
                async () => {
                  await partnerService.adminCreatePayout({
                    partnerId: Number(payoutForm.partnerId),
                    periodStart: payoutForm.periodStart,
                    periodEnd: payoutForm.periodEnd,
                    totalAmount: Number(payoutForm.totalAmount),
                    paymentMethod: payoutForm.paymentMethod.trim(),
                  });
                  setPayoutForm(defaultPayoutForm());
                },
                'Payout batch created.'
              );
            }}
          >
            <h3 className="dl-card-title" style={{ marginBottom: 10 }}>
              <Plus size={15} style={{ verticalAlign: 'middle' }} /> Create Weekly Payout Batch
            </h3>
            <div className="dl-grid-3" style={{ gap: 10 }}>
              <select
                className="dl-select"
                value={payoutForm.partnerId}
                onChange={(e) => setPayoutForm((p) => ({ ...p, partnerId: e.target.value }))}
                required
              >
                <option value="">Select partner...</option>
                {activeAssignablePartners.map((p) => (
                  <option key={p.partnerId} value={p.partnerId}>
                    {p.fullName} ({p.partnerCode})
                  </option>
                ))}
              </select>
              <input
                type="date"
                className="dl-input"
                value={payoutForm.periodStart}
                onChange={(e) => setPayoutForm((p) => ({ ...p, periodStart: e.target.value }))}
                required
              />
              <input
                type="date"
                className="dl-input"
                value={payoutForm.periodEnd}
                onChange={(e) => setPayoutForm((p) => ({ ...p, periodEnd: e.target.value }))}
                required
              />
              <input
                type="number"
                min="1"
                step="0.01"
                className="dl-input"
                placeholder="Amount (₹)"
                value={payoutForm.totalAmount}
                onChange={(e) => setPayoutForm((p) => ({ ...p, totalAmount: e.target.value }))}
                required
              />
              <input
                className="dl-input"
                placeholder="Payment Method"
                value={payoutForm.paymentMethod}
                onChange={(e) => setPayoutForm((p) => ({ ...p, paymentMethod: e.target.value }))}
              />
            </div>
            <div style={{ marginTop: 10 }}>
              <button type="submit" className="dl-btn dl-btn-primary dl-btn-sm" disabled={busyId === 'create_payout'}>
                Create Payout Batch
              </button>
            </div>
          </form>

          <div className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
              <h3 className="dl-card-title" style={{ margin: 0 }}>Payout Settlement Queue</h3>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {['ALL', 'PROCESSING', 'PENDING', 'PAID'].map((st) => (
                  <button
                    key={st}
                    type="button"
                    className={`dl-btn dl-btn-sm ${payoutStatusFilter === st ? 'dl-btn-primary' : 'dl-btn-outline'}`}
                    onClick={() => setPayoutStatusFilter(st)}
                  >
                    {st}
                  </button>
                ))}
              </div>
            </div>
            {(payoutsPage.content || []).length === 0 ? (
              <div style={{ fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>No payout batches found.</div>
            ) : (
              payoutsPage.content.map((pay) => (
                <div key={pay.id} style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
                  <div>
                    <strong>{pay.payoutReference}</strong> — {pay.partnerName} ({pay.partnerCode})
                    <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
                      {pay.periodStart} → {pay.periodEnd} · {pay.paymentMethod}
                      {pay.paidAt ? ` · Paid: ${formatDateTime(pay.paidAt)}` : ''}
                    </div>
                  </div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <strong>{formatCurrency(pay.totalAmount)}</strong>
                    <span className={`dl-badge ${getStatusBadgeClass(pay.payoutStatus)}`}>{pay.payoutStatus}</span>
                    {pay.payoutStatus !== 'PAID' && (
                      <button
                        type="button"
                        className="dl-btn dl-btn-success dl-btn-sm"
                        disabled={busyId === `settle_${pay.id}`}
                        onClick={() =>
                          runAction(
                            `settle_${pay.id}`,
                            () => partnerService.adminSettlePayout(pay.id),
                            `Payout ${pay.payoutReference} settled as PAID.`
                          )
                        }
                      >
                        <CheckCircle2 size={14} /> Mark Paid
                      </button>
                    )}
                  </div>
                </div>
              ))
            )}
            <PaginationBar
              page={payoutsPage.page || 0}
              totalPages={payoutsPage.totalPages || 0}
              totalElements={payoutsPage.totalElements || 0}
              onPageChange={(nextPage) => partnerService.adminGetPayouts(payoutStatusFilter, nextPage, 12).then(setPayoutsPage)}
            />
          </div>
        </div>
      )}

      {/* TAB 7: ANALYTICS & AUDIT TRAIL */}
      {tab === 'audit' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {analytics && (
            <div className="dl-card">
              <div className="dl-card-header" style={{ flexWrap: 'wrap', gap: 8 }}>
                <h3 className="dl-card-title" style={{ margin: 0 }}>Fleet Analytics ({analytics.period})</h3>
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  {['DAILY', 'WEEKLY', 'MONTHLY'].map((p) => (
                    <button
                      key={p}
                      type="button"
                      className={`dl-btn dl-btn-sm ${analyticsPeriod === p ? 'dl-btn-primary' : 'dl-btn-outline'}`}
                      onClick={() => setAnalyticsPeriod(p)}
                    >
                      {p}
                    </button>
                  ))}
                  <button
                    type="button"
                    className="dl-btn dl-btn-secondary dl-btn-sm"
                    onClick={async () => {
                      const blob = await partnerService.adminExportOperationsCsv(analyticsPeriod);
                      downloadBlobFile(blob, `deliverylog-operations-${analyticsPeriod.toLowerCase()}.csv`);
                    }}
                  >
                    <Download size={14} /> Export Operations CSV
                  </button>
                </div>
              </div>
              <div className="dl-grid-stats">
                <div style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)' }}>
                  <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>Delivered Orders</div>
                  <strong>{analytics.deliveredCount}</strong>
                </div>
                <div style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)' }}>
                  <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>Completion / On-Time</div>
                  <strong>{analytics.completionRatePct}% / {analytics.onTimeRatePct}%</strong>
                </div>
                <div style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)' }}>
                  <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>Fleet Earnings</div>
                  <strong>{formatCurrency(analytics.totalEarnings)}</strong>
                </div>
                <div style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)' }}>
                  <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>Cancellation Rate</div>
                  <strong>{analytics.cancellationRatePct}% ({analytics.cancelledOrRejectedCount})</strong>
                </div>
              </div>
            </div>
          )}

          <div className="dl-card">
            <h3 className="dl-card-title" style={{ marginBottom: 10 }}>Admin Audit Trail</h3>
            {(auditPage.content || []).length === 0 ? (
              <div style={{ fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>No administrative audit records yet.</div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {auditPage.content.map((a) => (
                  <div key={a.id} style={{ padding: 10, borderRadius: 10, background: 'var(--dl-bg-light)', fontSize: '0.84rem' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 6 }}>
                      <strong>{a.actionType}</strong>
                      <span style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>{formatDateTime(a.createdAt)}</span>
                    </div>
                    <div style={{ marginTop: 4 }}>{a.summary}</div>
                    <div style={{ fontSize: '0.74rem', color: 'var(--dl-text-muted)', marginTop: 2 }}>
                      By {a.actorEmail} · Target: {a.targetEntity}#{a.targetId} {a.requestId ? `· Req: ${a.requestId}` : ''}
                    </div>
                  </div>
                ))}
              </div>
            )}
            <PaginationBar
              page={auditPage.page || 0}
              totalPages={auditPage.totalPages || 0}
              totalElements={auditPage.totalElements || 0}
              onPageChange={(nextPage) => partnerService.adminGetAuditLogs(nextPage, 12).then(setAuditPage)}
            />
          </div>
        </div>
      )}
    </AppLayout>
  );
}
