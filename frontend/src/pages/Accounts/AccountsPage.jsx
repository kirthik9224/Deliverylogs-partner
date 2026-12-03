import { useEffect, useState, useCallback } from 'react';
import { Link2, Unlink, RefreshCw, ShieldAlert } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import { formatDateTime, getPlatformMeta, getStatusBadgeClass } from '../../utils/formatters';

export default function AccountsPage() {
  const [accounts, setAccounts] = useState([]);
  const [handles, setHandles] = useState({});
  const [loading, setLoading] = useState(true);
  const [busyPlatform, setBusyPlatform] = useState('');
  const [error, setError] = useState('');

  const loadAccounts = useCallback(async () => {
    setError('');
    try {
      const data = await partnerService.getAccounts();
      setAccounts(data);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load linked accounts.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAccounts();
  }, [loadAccounts]);

  const handleConnect = async (platformName) => {
    setBusyPlatform(platformName);
    setError('');
    try {
      await partnerService.connectAccount({
        platformName,
        displayHandle: handles[platformName] || '',
      });
      await loadAccounts();
    } catch (err) {
      setError(getErrorMessage(err, `Failed to connect ${platformName}.`));
    } finally {
      setBusyPlatform('');
    }
  };

  const handleDisconnect = async (account) => {
    setBusyPlatform(account.platformName);
    setError('');
    try {
      await partnerService.disconnectAccount(account.id);
      await loadAccounts();
    } catch (err) {
      setError(getErrorMessage(err, `Failed to disconnect ${account.platformName}.`));
    } finally {
      setBusyPlatform('');
    }
  };

  if (loading) {
    return (
      <AppLayout title="Account Linking">
        <Loading label="Loading platform integrations..." fullScreen />
      </AppLayout>
    );
  }

  return (
    <AppLayout title="Account Linking">
      <div className="dl-alert dl-alert-info" style={{ marginBottom: '18px' }}>
        <ShieldAlert size={18} style={{ flexShrink: 0, marginTop: 1 }} />
        <div>
          <strong>Demo Integration Architecture:</strong> Zomato, Swiggy, and Amazon connections operate through clearly labelled Demo Adapters. Official partner OAuth/API credentials are required before enabling live third-party account synchronization.
        </div>
      </div>

      {error && (
        <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
          {error}
        </div>
      )}

      <div className="dl-grid-3">
        {accounts.map((acc) => {
          const meta = getPlatformMeta(acc.platformName);
          const connected = acc.connectionStatus === 'CONNECTED';
          const busy = busyPlatform === acc.platformName;

          return (
            <div key={acc.id} className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                  <div
                    style={{
                      width: 42,
                      height: 42,
                      borderRadius: '12px',
                      background: meta.bg,
                      color: meta.color,
                      fontWeight: 800,
                      fontSize: '1.1rem',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                    }}
                  >
                    {meta.short}
                  </div>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: '1rem' }}>{meta.label}</div>
                    <div style={{ fontSize: '0.76rem', color: 'var(--dl-text-muted)' }}>
                      Mode: {acc.integrationMode}
                    </div>
                  </div>
                </div>
                <span className={`dl-badge ${getStatusBadgeClass(acc.connectionStatus)}`}>
                  {acc.connectionStatus}
                </span>
              </div>

              <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)', lineHeight: 1.45 }}>
                {acc.notice}
              </div>

              <div
                style={{
                  background: 'var(--dl-bg-light)',
                  borderRadius: '12px',
                  padding: '10px 12px',
                  fontSize: '0.82rem',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '4px',
                }}
              >
                <div>
                  <strong>Handle:</strong> {acc.displayHandle || 'Not linked'}
                </div>
                <div>
                  <strong>Last Sync:</strong> {formatDateTime(acc.lastSyncedAt)}
                </div>
              </div>

              {!connected && (
                <input
                  className="dl-input"
                  placeholder={`Optional ${meta.label} handle`}
                  value={handles[acc.platformName] || ''}
                  onChange={(e) =>
                    setHandles((prev) => ({ ...prev, [acc.platformName]: e.target.value }))
                  }
                />
              )}

              <div style={{ display: 'flex', gap: '8px', marginTop: 'auto' }}>
                {connected ? (
                  <>
                    <button
                      type="button"
                      className="dl-btn dl-btn-secondary dl-btn-sm"
                      style={{ flex: 1 }}
                      disabled={busy}
                      onClick={() => handleConnect(acc.platformName)}
                    >
                      <RefreshCw size={14} /> Sync Demo
                    </button>
                    <button
                      type="button"
                      className="dl-btn dl-btn-danger dl-btn-sm"
                      style={{ flex: 1 }}
                      disabled={busy}
                      onClick={() => handleDisconnect(acc)}
                    >
                      <Unlink size={14} /> Disconnect
                    </button>
                  </>
                ) : (
                  <button
                    type="button"
                    className="dl-btn dl-btn-primary dl-btn-block dl-btn-sm"
                    disabled={busy}
                    onClick={() => handleConnect(acc.platformName)}
                  >
                    <Link2 size={14} /> {busy ? 'Connecting...' : `Connect ${meta.label}`}
                  </button>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </AppLayout>
  );
}
