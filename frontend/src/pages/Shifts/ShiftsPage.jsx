import { useEffect, useState, useCallback } from 'react';
import { CalendarClock, CheckCircle2, Clock, LogIn, LogOut, Play, Plus, Square, XCircle } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import { useAuth } from '../../hooks/useAuth';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatDateOnly, formatDateTime, getStatusBadgeClass } from '../../utils/formatters';

function defaultScheduleSlot() {
  const start = new Date(Date.now() + 2 * 3600 * 1000);
  const end = new Date(start.getTime() + 4 * 3600 * 1000);
  const toLocal = (d) => new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  return { shiftTitle: 'Scheduled Zone Slot', scheduledStart: toLocal(start), scheduledEnd: toLocal(end), notes: '' };
}

export default function ShiftsPage() {
  const { user, refreshProfile } = useAuth();
  const [shifts, setShifts] = useState([]);
  const [attendance, setAttendance] = useState({ content: [], summary: null });
  const [shiftTitle, setShiftTitle] = useState('Evening Delivery Shift');
  const [scheduleForm, setScheduleForm] = useState(() => defaultScheduleSlot());
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const loadShifts = useCallback(async () => {
    setError('');
    try {
      const [shiftsRes, attRes] = await Promise.all([
        partnerService.getShifts(),
        partnerService.getAttendance(0, 5),
      ]);
      setShifts(shiftsRes);
      setAttendance(attRes || { content: [], summary: null });
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load shifts.'));
    } finally {
      setLoading(false);
    }
  }, []);

  const handleAttendanceCheckIn = async () => {
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const res = await partnerService.checkInAttendance('');
      setMessage(`Attendance checked in (${res.adherenceStatus}).`);
      await Promise.all([loadShifts(), refreshProfile()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Attendance check-in failed.'));
    } finally {
      setBusy(false);
    }
  };

  const handleAttendanceCheckOut = async () => {
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const res = await partnerService.checkOutAttendance('');
      setMessage(`Checked out. Logged ${res.workedMinutes} attendance minutes.`);
      await loadShifts();
    } catch (err) {
      setError(getErrorMessage(err, 'Attendance check-out failed.'));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    loadShifts();
  }, [loadShifts]);

  const activeShift = shifts.find((s) => s.status === 'ACTIVE');
  const scheduledShifts = shifts.filter((s) => s.status === 'SCHEDULED');
  const historyShifts = shifts.filter((s) => s.status !== 'ACTIVE' && s.status !== 'SCHEDULED');

  const handleStart = async (shiftId = null) => {
    setBusy(true);
    setError('');
    try {
      await partnerService.startShift(shiftId ? { shiftId } : { shiftTitle });
      await Promise.all([loadShifts(), refreshProfile()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not start shift.'));
    } finally {
      setBusy(false);
    }
  };

  const handleEnd = async (shiftId) => {
    setBusy(true);
    setError('');
    setMessage('');
    try {
      await partnerService.endShift({ shiftId });
      await Promise.all([loadShifts(), refreshProfile()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not end shift.'));
    } finally {
      setBusy(false);
    }
  };

  const handleSchedule = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    setMessage('');
    try {
      await partnerService.scheduleShift({
        shiftTitle: scheduleForm.shiftTitle.trim(),
        scheduledStart: `${scheduleForm.scheduledStart}:00`,
        scheduledEnd: `${scheduleForm.scheduledEnd}:00`,
        notes: scheduleForm.notes.trim(),
      });
      setMessage('Shift slot scheduled cleanly.');
      setScheduleForm(defaultScheduleSlot());
      await loadShifts();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not schedule shift slot.'));
    } finally {
      setBusy(false);
    }
  };

  const handleCancelShift = async (shiftId) => {
    if (!window.confirm('Cancel this scheduled shift slot?')) return;
    setBusy(true);
    setError('');
    setMessage('');
    try {
      await partnerService.cancelShift(shiftId);
      setMessage('Scheduled shift cancelled.');
      await loadShifts();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not cancel scheduled shift.'));
    } finally {
      setBusy(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="My Shifts">
        <Loading label="Loading shift schedule..." fullScreen />
      </AppLayout>
    );
  }

  return (
    <AppLayout title="My Shifts">
      {message && (
        <div className="dl-alert dl-alert-success" style={{ marginBottom: '16px' }}>
          {message}
        </div>
      )}
      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      <div className="dl-card" style={{ marginBottom: '18px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
          <div>
            <div style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
              Partner Availability: <strong>{user?.availabilityStatus || 'ONLINE'}</strong>
            </div>
            <h2 style={{ margin: '4px 0 0', fontSize: '1.15rem' }}>
              {activeShift ? `Active: ${activeShift.shiftTitle}` : 'No Active Shift Running'}
            </h2>
            {activeShift && (
              <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)', marginTop: '4px' }}>
                Started at {formatDateTime(activeShift.actualStart)}
              </div>
            )}
          </div>

          {activeShift ? (
            <button
              type="button"
              className="dl-btn dl-btn-danger"
              disabled={busy}
              onClick={() => handleEnd(activeShift.id)}
            >
              <Square size={16} /> End Shift
            </button>
          ) : (
            <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
              <input
                className="dl-input"
                style={{ width: '210px' }}
                value={shiftTitle}
                onChange={(e) => setShiftTitle(e.target.value)}
                aria-label="Shift title"
              />
              <button
                type="button"
                className="dl-btn dl-btn-primary"
                disabled={busy}
                onClick={() => handleStart(null)}
              >
                <Play size={16} /> Start Shift
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Daily Attendance Check-In / Adherence Card */}
      <div className="dl-card" style={{ marginBottom: '20px' }}>
        <div className="dl-card-header" style={{ flexWrap: 'wrap' }}>
          <div>
            <h2 className="dl-card-title" style={{ margin: 0 }}>Daily Attendance & Adherence</h2>
            <span style={{ fontSize: '0.8rem', color: 'var(--dl-text-muted)' }}>
              {attendance.summary
                ? `30-Day Adherence: ${attendance.summary.adherencePct}% (${attendance.summary.onTimeDays} On-Time / ${attendance.summary.lateDays} Late)`
                : 'Check in at the start of your working day'}
            </span>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {attendance.summary?.currentlyCheckedIn ? (
              <button
                type="button"
                className="dl-btn dl-btn-danger dl-btn-sm"
                disabled={busy}
                onClick={handleAttendanceCheckOut}
              >
                <LogOut size={14} /> Check Out Today
              </button>
            ) : (
              <button
                type="button"
                className="dl-btn dl-btn-success dl-btn-sm"
                disabled={busy}
                onClick={handleAttendanceCheckIn}
              >
                <LogIn size={14} /> Check In Today
              </button>
            )}
          </div>
        </div>
        {(attendance.content || []).length > 0 && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {attendance.content.map((a) => (
              <div
                key={a.id}
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 8,
                  padding: '8px 10px',
                  borderRadius: '10px',
                  background: 'var(--dl-bg-light)',
                  fontSize: '0.84rem',
                }}
              >
                <span>
                  <strong>{formatDateOnly(a.attendanceDate)}</strong>
                  {a.shiftTitle ? ` • ${a.shiftTitle}` : ''} • In: {formatDateTime(a.checkInAt)}
                  {a.checkOutAt ? ` • Out: ${formatDateTime(a.checkOutAt)} (${a.workedMinutes}m)` : ' • Active'}
                </span>
                <span className={`dl-badge ${a.adherenceStatus === 'ON_TIME' ? 'dl-badge-success' : 'dl-badge-warning'}`}>
                  <CheckCircle2 size={12} style={{ marginRight: 4 }} />
                  {a.adherenceStatus}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="dl-grid-2">
        <section>
          <h2 className="dl-section-title">Scheduled Shifts</h2>
          {scheduledShifts.length === 0 ? (
            <div className="dl-empty-state">
              <CalendarClock size={32} style={{ color: 'var(--dl-secondary)' }} />
              <h3>No Scheduled Slots</h3>
              <p>Start an on-demand shift above whenever you are ready to deliver.</p>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              {scheduledShifts.map((s) => (
                <div key={s.id} className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <strong>{s.shiftTitle}</strong>
                    <span className={`dl-badge ${getStatusBadgeClass(s.status)}`}>{s.status}</span>
                  </div>
                  <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>
                    {formatDateTime(s.scheduledStart)} → {formatDateTime(s.scheduledEnd)}
                  </div>
                  <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                    {!activeShift && (
                      <button
                        type="button"
                        className="dl-btn dl-btn-primary dl-btn-sm"
                        disabled={busy}
                        onClick={() => handleStart(s.id)}
                      >
                        <Play size={14} /> Start Scheduled Shift
                      </button>
                    )}
                    <button
                      type="button"
                      className="dl-btn dl-btn-danger dl-btn-sm"
                      disabled={busy}
                      onClick={() => handleCancelShift(s.id)}
                    >
                      <XCircle size={14} /> Cancel Slot
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}

          <form onSubmit={handleSchedule} className="dl-card" style={{ marginTop: '14px' }}>
            <h3 className="dl-card-title" style={{ marginBottom: '10px' }}>Schedule Future Shift</h3>
            <div className="dl-field">
              <label className="dl-label" htmlFor="sched-title">Shift Title</label>
              <input
                id="sched-title"
                className="dl-input"
                value={scheduleForm.shiftTitle}
                onChange={(e) => setScheduleForm((p) => ({ ...p, shiftTitle: e.target.value }))}
                required
              />
            </div>
            <div className="dl-grid-2">
              <div className="dl-field">
                <label className="dl-label" htmlFor="sched-start">Start Time</label>
                <input
                  id="sched-start"
                  type="datetime-local"
                  className="dl-input"
                  value={scheduleForm.scheduledStart}
                  onChange={(e) => setScheduleForm((p) => ({ ...p, scheduledStart: e.target.value }))}
                  required
                />
              </div>
              <div className="dl-field">
                <label className="dl-label" htmlFor="sched-end">End Time</label>
                <input
                  id="sched-end"
                  type="datetime-local"
                  className="dl-input"
                  value={scheduleForm.scheduledEnd}
                  onChange={(e) => setScheduleForm((p) => ({ ...p, scheduledEnd: e.target.value }))}
                  required
                />
              </div>
            </div>
            <button type="submit" className="dl-btn dl-btn-secondary dl-btn-sm" disabled={busy}>
              <Plus size={14} /> Schedule Shift Slot
            </button>
          </form>
        </section>

        <section>
          <h2 className="dl-section-title">Shift History</h2>
          {historyShifts.length === 0 ? (
            <div className="dl-empty-state">
              <Clock size={32} style={{ color: 'var(--dl-secondary)' }} />
              <h3>No Completed Shifts Yet</h3>
              <p>Completed working hours will appear here after you end a shift.</p>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              {historyShifts.map((s) => (
                <div key={s.id} className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <strong>{s.shiftTitle}</strong>
                    <span className={`dl-badge ${getStatusBadgeClass(s.status)}`}>{s.status}</span>
                  </div>
                  <div style={{ fontSize: '0.83rem', color: 'var(--dl-text-muted)' }}>
                    {formatDateTime(s.actualStart)} → {formatDateTime(s.actualEnd)}
                  </div>
                  <div style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--dl-primary-dark)' }}>
                    Working Hours: {(s.workingMinutes / 60).toFixed(2)} hrs ({s.workingMinutes} min)
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </AppLayout>
  );
}
