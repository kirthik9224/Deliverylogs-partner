import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Truck } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { getErrorMessage } from '../../services/api';
import { validatePasswordStrength, validatePhoneNumber } from '../../utils/validators';

export default function RegisterPage() {
  const navigate = useNavigate();
  const { register } = useAuth();

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    mobileNumber: '',
    password: '',
    confirmPassword: '',
    vehicleType: 'Electric Scooter',
    vehicleNumber: '',
    licenseNumber: '',
    city: 'Bengaluru',
    deliveryZone: 'Central Zone',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const updateField = (field, value) => setForm((prev) => ({ ...prev, [field]: value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!form.fullName.trim() || !form.email.trim()) {
      setError('Full name and email are required.');
      return;
    }
    const phoneCheck = validatePhoneNumber(form.mobileNumber);
    if (!phoneCheck.valid) {
      setError(phoneCheck.error);
      return;
    }
    const passwordCheck = validatePasswordStrength(form.password);
    if (!passwordCheck.valid) {
      setError(passwordCheck.error);
      return;
    }
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    if (!form.vehicleNumber.trim()) {
      setError('Vehicle registration number is required.');
      return;
    }

    setLoading(true);
    try {
      const { confirmPassword, ...rest } = form;
      await register({ ...rest, mobileNumber: phoneCheck.value });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(getErrorMessage(err, 'Registration failed. Please review your details.'));
    } finally {
      setLoading(false);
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
      <div className="dl-card" style={{ width: '100%', maxWidth: '520px', padding: '28px 24px', boxShadow: 'var(--dl-shadow-md)' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '18px' }}>
          <div
            style={{
              width: 44,
              height: 44,
              borderRadius: '13px',
              background: 'var(--dl-primary)',
              color: '#FFFFFF',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Truck size={22} />
          </div>
          <div>
            <h1 style={{ margin: 0, fontSize: '1.25rem' }}>Partner Registration</h1>
            <p style={{ margin: 0, fontSize: '0.84rem', color: 'var(--dl-text-muted)' }}>
              Create your DeliveryLog partner profile
            </p>
          </div>
        </div>

        {error && (
          <div className="dl-alert dl-alert-danger" role="alert" style={{ marginBottom: '14px' }}>
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} noValidate>
          <div className="dl-field">
            <label className="dl-label" htmlFor="reg-name">Full Name</label>
            <input
              id="reg-name"
              className="dl-input"
              value={form.fullName}
              onChange={(e) => updateField('fullName', e.target.value)}
              placeholder="e.g., Arjun Sharma"
              required
            />
          </div>

          <div className="dl-grid-2">
            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-email">Email Address</label>
              <input
                id="reg-email"
                type="email"
                className="dl-input"
                value={form.email}
                onChange={(e) => updateField('email', e.target.value)}
                placeholder="partner@example.com"
                required
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-mobile">Phone Number (10 digits)</label>
              <input
                id="reg-mobile"
                className="dl-input"
                type="tel"
                inputMode="numeric"
                value={form.mobileNumber}
                onChange={(e) => updateField('mobileNumber', e.target.value)}
                placeholder="9876543210"
                required
              />
            </div>
          </div>

          <div className="dl-grid-2">
            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-pass">Password</label>
              <input
                id="reg-pass"
                type="password"
                className="dl-input"
                value={form.password}
                onChange={(e) => updateField('password', e.target.value)}
                placeholder="Min 8 chars (A-Z, a-z, 0-9)"
                required
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-confirm">Confirm Password</label>
              <input
                id="reg-confirm"
                type="password"
                className="dl-input"
                value={form.confirmPassword}
                onChange={(e) => updateField('confirmPassword', e.target.value)}
                placeholder="Re-enter password"
                required
              />
            </div>
          </div>

          <div style={{ paddingTop: '6px', marginBottom: '10px', fontSize: '0.84rem', fontWeight: 700, color: 'var(--dl-primary-dark)' }}>
            Delivery Partner Vehicle & Zone Details
          </div>

          <div className="dl-grid-2">
            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-vehicle-type">Vehicle Type</label>
              <select
                id="reg-vehicle-type"
                className="dl-select"
                value={form.vehicleType}
                onChange={(e) => updateField('vehicleType', e.target.value)}
              >
                <option value="Motorcycle">Motorcycle</option>
                <option value="Electric Scooter">Electric Scooter</option>
                <option value="Bicycle">Bicycle</option>
                <option value="Car / Van">Car / Van</option>
              </select>
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-vehicle-num">Vehicle Number</label>
              <input
                id="reg-vehicle-num"
                className="dl-input"
                value={form.vehicleNumber}
                onChange={(e) => updateField('vehicleNumber', e.target.value)}
                placeholder="KA-01-EV-4829"
                required
              />
            </div>
          </div>

          <div className="dl-grid-3">
            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-license">License Number</label>
              <input
                id="reg-license"
                className="dl-input"
                value={form.licenseNumber}
                onChange={(e) => updateField('licenseNumber', e.target.value)}
                placeholder="Optional for bicycle"
              />
            </div>
            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-city">City</label>
              <input
                id="reg-city"
                className="dl-input"
                value={form.city}
                onChange={(e) => updateField('city', e.target.value)}
              />
            </div>
            <div className="dl-field">
              <label className="dl-label" htmlFor="reg-zone">Zone</label>
              <input
                id="reg-zone"
                className="dl-input"
                value={form.deliveryZone}
                onChange={(e) => updateField('deliveryZone', e.target.value)}
              />
            </div>
          </div>

          <button type="submit" className="dl-btn dl-btn-primary dl-btn-block" disabled={loading}>
            {loading ? 'Creating Account...' : 'Create Partner Account'}
          </button>
        </form>

        <p style={{ textAlign: 'center', marginTop: '16px', marginBottom: 0, fontSize: '0.88rem', color: 'var(--dl-text-muted)' }}>
          Already registered?{' '}
          <Link to="/login" style={{ color: 'var(--dl-primary)', fontWeight: 600 }}>
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
