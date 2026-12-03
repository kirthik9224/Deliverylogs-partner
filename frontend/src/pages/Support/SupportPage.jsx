import { useEffect, useState, useCallback } from 'react';
import { HelpCircle, Mail, PhoneCall, Send } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatDateTime, getStatusBadgeClass } from '../../utils/formatters';

export default function SupportPage() {
  const [faqs, setFaqs] = useState([]);
  const [tickets, setTickets] = useState([]);
  const [faqFilter, setFaqFilter] = useState('');
  const [form, setForm] = useState({
    category: 'Orders',
    subject: '',
    description: '',
    priority: 'MEDIUM',
  });
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadSupport = useCallback(async () => {
    setError('');
    try {
      const [faqsRes, ticketsRes] = await Promise.all([
        partnerService.getFaqs(),
        partnerService.getSupportTickets(),
      ]);
      setFaqs(faqsRes);
      setTickets(ticketsRes);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load support center.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSupport();
  }, [loadSupport]);

  const handleSubmitTicket = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!form.subject.trim() || !form.description.trim()) {
      setError('Subject and description are required.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await partnerService.createSupportTicket(form);
      setForm({ category: 'Orders', subject: '', description: '', priority: 'MEDIUM' });
      setMessage(`Support ticket ${created.ticketNumber} submitted.`);
      await loadSupport();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not submit support ticket.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Support & Help Centre">
        <Loading label="Loading help centre..." fullScreen />
      </AppLayout>
    );
  }

  const filteredFaqs = faqs.filter(
    (f) =>
      f.question.toLowerCase().includes(faqFilter.toLowerCase()) ||
      f.answer.toLowerCase().includes(faqFilter.toLowerCase())
  );

  return (
    <AppLayout title="Support & Help Centre">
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

      <div className="dl-grid-2">
        <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
          <div className="dl-card">
            <h2 className="dl-card-title" style={{ marginBottom: '10px' }}>Contact Partner Support</h2>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '8px', fontSize: '0.88rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                <PhoneCall size={16} style={{ color: 'var(--dl-primary)' }} />
                <span>Partner Helpline: <strong>+91 80 4123 9000</strong> (6 AM – 11 PM)</span>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                <Mail size={16} style={{ color: 'var(--dl-primary)' }} />
                <span>Email: <strong>support@deliverylog.demo</strong></span>
              </div>
            </div>
          </div>

          <div className="dl-card">
            <div className="dl-card-header">
              <h2 className="dl-card-title">Frequently Asked Questions</h2>
              <HelpCircle size={18} style={{ color: 'var(--dl-primary)' }} />
            </div>
            <input
              className="dl-input"
              style={{ marginBottom: '12px' }}
              placeholder="Search FAQs..."
              value={faqFilter}
              onChange={(e) => setFaqFilter(e.target.value)}
            />
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              {filteredFaqs.map((faq) => (
                <div
                  key={faq.id}
                  style={{
                    padding: '12px',
                    borderRadius: '12px',
                    background: 'var(--dl-bg-light)',
                    border: '1px solid var(--dl-border)',
                  }}
                >
                  <div style={{ fontWeight: 600, fontSize: '0.9rem', marginBottom: '4px' }}>{faq.question}</div>
                  <div style={{ fontSize: '0.83rem', color: 'var(--dl-text-muted)', lineHeight: 1.45 }}>
                    {faq.answer}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
          <div className="dl-card">
            <h2 className="dl-card-title" style={{ marginBottom: '12px' }}>Raise a Support Ticket</h2>
            <form onSubmit={handleSubmitTicket}>
              <div className="dl-grid-2">
                <div className="dl-field">
                  <label className="dl-label" htmlFor="sup-cat">Category</label>
                  <select
                    id="sup-cat"
                    className="dl-select"
                    value={form.category}
                    onChange={(e) => setForm((p) => ({ ...p, category: e.target.value }))}
                  >
                    <option value="Orders">Orders</option>
                    <option value="Payouts">Payouts</option>
                    <option value="Tracking">Tracking & GPS</option>
                    <option value="Account">Account Linking</option>
                    <option value="Shifts">Shifts</option>
                  </select>
                </div>

                <div className="dl-field">
                  <label className="dl-label" htmlFor="sup-prio">Priority</label>
                  <select
                    id="sup-prio"
                    className="dl-select"
                    value={form.priority}
                    onChange={(e) => setForm((p) => ({ ...p, priority: e.target.value }))}
                  >
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                  </select>
                </div>
              </div>

              <div className="dl-field">
                <label className="dl-label" htmlFor="sup-subj">Subject</label>
                <input
                  id="sup-subj"
                  className="dl-input"
                  value={form.subject}
                  onChange={(e) => setForm((p) => ({ ...p, subject: e.target.value }))}
                  placeholder="Brief summary of the issue"
                  required
                />
              </div>

              <div className="dl-field">
                <label className="dl-label" htmlFor="sup-desc">Description</label>
                <textarea
                  id="sup-desc"
                  className="dl-textarea"
                  rows={3}
                  value={form.description}
                  onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
                  placeholder="Include order ID or payout reference if applicable"
                  required
                />
              </div>

              <button type="submit" className="dl-btn dl-btn-primary" disabled={submitting}>
                <Send size={15} /> {submitting ? 'Submitting...' : 'Submit Ticket'}
              </button>
            </form>
          </div>

          <div className="dl-card">
            <h2 className="dl-card-title" style={{ marginBottom: '12px' }}>My Support Tickets</h2>
            {tickets.length === 0 ? (
              <div style={{ fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>No tickets raised yet.</div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {tickets.map((t) => (
                  <div
                    key={t.id}
                    style={{
                      padding: '12px',
                      borderRadius: '12px',
                      border: '1px solid var(--dl-border)',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px' }}>
                      <strong>{t.ticketNumber} • {t.subject}</strong>
                      <span className={`dl-badge ${getStatusBadgeClass(t.status)}`}>{t.status}</span>
                    </div>
                    <div style={{ fontSize: '0.82rem', color: 'var(--dl-text-muted)', marginTop: 4 }}>
                      {t.category} • {formatDateTime(t.createdAt)}
                    </div>
                    {t.resolutionNotes && (
                      <div style={{ fontSize: '0.82rem', color: 'var(--dl-success)', marginTop: 6 }}>
                        Resolution: {t.resolutionNotes}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
