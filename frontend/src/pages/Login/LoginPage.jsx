import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail, Truck, KeyRound } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { authService } from '../../services/authService';
import { getErrorMessage } from '../../services/api';
import { validatePasswordStrength } from '../../utils/validators';

export default function LoginPage() {
  const navigate = useNavigate();
  const { login } = useAuth();

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [rememberMe, setRememberMe] = useState(true);
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [showForgotModal, setShowForgotModal] = useState(false);
  const [forgotIdentifier, setForgotIdentifier] = useState('');
  const [resetMode, setResetMode] = useState(false);
  const [resetToken, setResetToken] = useState('');
  const [resetNewPassword, setResetNewPassword] = useState('');
  const [forgotMessage, setForgotMessage] = useState('');
  const [forgotError, setForgotError] = useState('');
  const [forgotLoading, setForgotLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!identifier.trim()) {
      setError('Please enter your email or mobile number.');
      return;
    }
    if (!password) {
      setError('Please enter your password.');
      return;
    }

    setLoading(true);
    try {
      await login({ identifier: identifier.trim(), password, rememberMe });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(getErrorMessage(err, 'Login failed. Please check your credentials.'));
    } finally {
      setLoading(false);
    }
  };

  const handleFillDemo = () => {
    setIdentifier('arjun.sharma@deliverylog.demo');
    setPassword('Demo@123');
    setError('');
  };

  const handleForgotSubmit = async (e) => {
    e.preventDefault();
    setForgotError('');
    setForgotMessage('');
    if (resetMode) {
      if (!resetToken.trim()) {
        setForgotError('Please enter your password reset token.');
        return;
      }
      const pwCheck = validatePasswordStrength(resetNewPassword);
      if (!pwCheck.valid) {
        setForgotError(pwCheck.error);
        return;
      }
      setForgotLoading(true);
      try {
        const res = await authService.resetPassword(resetToken.trim(), resetNewPassword);
        setForgotMessage(res.message);
        setResetToken('');
        setResetNewPassword('');
      } catch (err) {
        setForgotError(getErrorMessage(err));
      } finally {
        setForgotLoading(false);
      }
      return;
    }

    if (!forgotIdentifier.trim()) return;
    setForgotLoading(true);
    try {
      const res = await authService.forgotPassword(forgotIdentifier.trim());
      setForgotMessage(res.message);
    } catch (err) {
      setForgotError(getErrorMessage(err));
    } finally {
      setForgotLoading(false);
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        background: 'var(--dl-bg-light)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '24px 16px',
      }}
    >
      <div className="dl-card" style={{ width: '100%', maxWidth: '430px', padding: '28px 24px', boxShadow: 'var(--dl-shadow-md)' }}>
        <div style={{ textAlign: 'center', marginBottom: '22px' }}>
          <div
            style={{
              width: 52,
              height: 52,
              borderRadius: '15px',
              background: 'var(--dl-primary)',
              color: '#FFFFFF',
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
              marginBottom: '10px',
            }}
          >
            <Truck size={26} />
          </div>
          <h1 style={{ margin: '0 0 4px', fontSize: '1.35rem' }}>Sign in to DeliveryLog</h1>
          <p style={{ margin: 0, fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>
            Access your assignments, tracking, and payouts
          </p>
        </div>

        {error && (
          <div className="dl-alert dl-alert-danger" role="alert" style={{ marginBottom: '14px' }}>
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} noValidate>
          <div className="dl-field">
            <label className="dl-label" htmlFor="login-identifier">
              Email or Mobile Number
            </label>
            <div style={{ position: 'relative' }}>
              <Mail
                size={16}
                style={{ position: 'absolute', left: 12, top: '50%', transform: 'translateY(-50%)', color: 'var(--dl-text-muted)' }}
              />
              <input
                id="login-identifier"
                type="text"
                className="dl-input"
                style={{ paddingLeft: '36px' }}
                placeholder="arjun.sharma@deliverylog.demo or 9876543210"
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
                autoComplete="username"
              />
            </div>
          </div>

          <div className="dl-field">
            <label className="dl-label" htmlFor="login-password">
              Password
            </label>
            <div style={{ position: 'relative' }}>
              <Lock
                size={16}
                style={{ position: 'absolute', left: 12, top: '50%', transform: 'translateY(-50%)', color: 'var(--dl-text-muted)' }}
              />
              <input
                id="login-password"
                type={showPassword ? 'text' : 'password'}
                className="dl-input"
                style={{ paddingLeft: '36px', paddingRight: '40px' }}
                placeholder="Enter your password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                autoComplete="current-password"
              />
              <button
                type="button"
                aria-label={showPassword ? 'Hide password' : 'Show password'}
                onClick={() => setShowPassword((v) => !v)}
                style={{
                  position: 'absolute',
                  right: 10,
                  top: '50%',
                  transform: 'translateY(-50%)',
                  background: 'none',
                  border: 'none',
                  color: 'var(--dl-text-muted)',
                  padding: 4,
                }}
              >
                {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
              </button>
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '18px', fontSize: '0.84rem' }}>
            <label style={{ display: 'inline-flex', alignItems: 'center', gap: '7px', cursor: 'pointer' }}>
              <input
                type="checkbox"
                checked={rememberMe}
                onChange={(e) => setRememberMe(e.target.checked)}
              />
              <span>Remember me</span>
            </label>

            <button
              type="button"
              onClick={() => {
                setForgotMessage('');
                setShowForgotModal(true);
              }}
              style={{ background: 'none', border: 'none', color: 'var(--dl-primary)', fontWeight: 600, padding: 0 }}
            >
              Forgot password?
            </button>
          </div>

          <button type="submit" className="dl-btn dl-btn-primary dl-btn-block" disabled={loading}>
            {loading ? 'Signing in...' : 'Login'}
          </button>
        </form>

        <div
          style={{
            marginTop: '14px',
            padding: '10px 12px',
            borderRadius: '12px',
            background: 'var(--dl-bg-light)',
            border: '1px solid var(--dl-border)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: '8px',
            fontSize: '0.8rem',
          }}
        >
          <span style={{ color: 'var(--dl-text-muted)' }}>
            Demo Partner: <strong>arjun.sharma@deliverylog.demo</strong>
          </span>
          <button type="button" className="dl-btn dl-btn-secondary dl-btn-sm" onClick={handleFillDemo}>
            <KeyRound size={14} /> Fill Demo
          </button>
        </div>

        <p style={{ textAlign: 'center', marginTop: '18px', marginBottom: 0, fontSize: '0.88rem', color: 'var(--dl-text-muted)' }}>
          New delivery partner?{' '}
          <Link to="/register" style={{ color: 'var(--dl-primary)', fontWeight: 600 }}>
            Create an account
          </Link>
        </p>
      </div>

      {showForgotModal && (
        <div className="dl-modal-backdrop" onClick={() => setShowForgotModal(false)}>
          <div className="dl-modal" onClick={(e) => e.stopPropagation()}>
            <h2 style={{ margin: '0 0 8px', fontSize: '1.1rem' }}>
              {resetMode ? 'Set New Password' : 'Reset Password'}
            </h2>
            <p style={{ margin: '0 0 14px', fontSize: '0.86rem', color: 'var(--dl-text-muted)' }}>
              {resetMode
                ? 'Enter the single-use reset token provided by Operations along with your new password.'
                : 'Enter your registered email address or mobile number to request password reset instructions.'}
            </p>
            <form onSubmit={handleForgotSubmit}>
              {!resetMode ? (
                <div className="dl-field">
                  <label className="dl-label" htmlFor="forgot-id">Email or Mobile Number</label>
                  <input
                    id="forgot-id"
                    className="dl-input"
                    value={forgotIdentifier}
                    onChange={(e) => setForgotIdentifier(e.target.value)}
                    placeholder="partner@example.com"
                    required
                  />
                </div>
              ) : (
                <>
                  <div className="dl-field">
                    <label className="dl-label" htmlFor="reset-token-input">Reset Token</label>
                    <input
                      id="reset-token-input"
                      className="dl-input"
                      value={resetToken}
                      onChange={(e) => setResetToken(e.target.value)}
                      placeholder="Paste single-use reset token"
                      required
                    />
                  </div>
                  <div className="dl-field">
                    <label className="dl-label" htmlFor="reset-new-pw">New Password</label>
                    <input
                      id="reset-new-pw"
                      type="password"
                      className="dl-input"
                      value={resetNewPassword}
                      onChange={(e) => setResetNewPassword(e.target.value)}
                      placeholder="Min 8 chars (A-Z, a-z, 0-9)"
                      required
                    />
                  </div>
                </>
              )}
              {forgotError && (
                <div className="dl-alert dl-alert-danger" style={{ marginBottom: '12px' }}>
                  {forgotError}
                </div>
              )}
              {forgotMessage && (
                <div className="dl-alert dl-alert-info" style={{ marginBottom: '12px' }}>
                  {forgotMessage}
                </div>
              )}
              <div style={{ display: 'flex', gap: '8px', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap' }}>
                <button
                  type="button"
                  style={{ background: 'none', border: 'none', color: 'var(--dl-primary)', fontWeight: 600, padding: 0, fontSize: '0.84rem' }}
                  onClick={() => {
                    setResetMode((v) => !v);
                    setForgotError('');
                    setForgotMessage('');
                  }}
                >
                  {resetMode ? 'Back to Request Reset' : 'Have a reset token?'}
                </button>
                <div style={{ display: 'flex', gap: '8px' }}>
                  <button type="button" className="dl-btn dl-btn-outline" onClick={() => setShowForgotModal(false)}>
                    Close
                  </button>
                  <button type="submit" className="dl-btn dl-btn-primary" disabled={forgotLoading}>
                    {forgotLoading ? 'Submitting...' : resetMode ? 'Update Password' : 'Request Reset'}
                  </button>
                </div>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
