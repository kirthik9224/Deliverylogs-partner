import { useEffect, useState } from 'react';
import { Save, User as UserIcon } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import { useAuth } from '../../context/AuthContext';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';

export default function ProfilePage() {
  const { updateLocalUser } = useAuth();
  const [profile, setProfile] = useState(null);
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    partnerService
      .getProfile()
      .then((data) => {
        setProfile(data);
        setForm({
          fullName: data.fullName || '',
          mobileNumber: data.mobileNumber || '',
          vehicleType: data.vehicleType || 'Motorcycle',
          vehicleNumber: data.vehicleNumber || '',
          licenseNumber: data.licenseNumber || '',
          city: data.city || '',
          deliveryZone: data.deliveryZone || '',
          profilePhotoUrl: data.profilePhotoUrl || '',
        });
      })
      .catch((err) => setError(getErrorMessage(err, 'Failed to load profile.')))
      .finally(() => setLoading(false));
  }, []);

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!form.fullName?.trim() || !form.mobileNumber?.trim() || !form.vehicleNumber?.trim()) {
      setError('Full name, mobile number, and vehicle number are required.');
      return;
    }

    setSaving(true);
    try {
      const updated = await partnerService.updateProfile(form);
      setProfile(updated);
      updateLocalUser(updated);
      setEditing(false);
      setMessage('Profile changes saved.');
    } catch (err) {
      setError(getErrorMessage(err, 'Could not update profile.'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <AppLayout title="Profile">
        <Loading label="Loading partner profile..." fullScreen />
      </AppLayout>
    );
  }

  return (
    <AppLayout title="Profile">
      <div className="dl-card" style={{ maxWidth: '680px', margin: '0 auto' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '16px', flexWrap: 'wrap', marginBottom: '20px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
            {profile?.profilePhotoUrl ? (
              <img
                src={profile.profilePhotoUrl}
                alt={profile.fullName}
                style={{ width: 64, height: 64, borderRadius: '18px', objectFit: 'cover', border: '1px solid var(--dl-border)' }}
              />
            ) : (
              <div
                style={{
                  width: 64,
                  height: 64,
                  borderRadius: '18px',
                  background: 'var(--dl-primary)',
                  color: '#FFFFFF',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  fontSize: '1.5rem',
                  fontWeight: 700,
                }}
              >
                {(profile?.fullName || 'P')[0]}
              </div>
            )}
            <div>
              <h2 style={{ margin: 0, fontSize: '1.2rem' }}>{profile?.fullName}</h2>
              <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)', marginTop: 2 }}>
                {profile?.partnerCode} • ★ {profile?.rating} • {profile?.totalCompletedDeliveries} deliveries
              </div>
            </div>
          </div>

          <button
            type="button"
            className="dl-btn dl-btn-secondary dl-btn-sm"
            onClick={() => {
              setEditing((v) => !v);
              setMessage('');
              setError('');
            }}
          >
            <UserIcon size={15} /> {editing ? 'Cancel Edit' : 'Edit Profile'}
          </button>
        </div>

        {message && (
          <div className="dl-alert dl-alert-success" style={{ marginBottom: '14px' }}>
            {message}
          </div>
        )}
        {error && (
          <div className="dl-alert dl-alert-danger" style={{ marginBottom: '14px' }}>
            {error}
          </div>
        )}

        <form onSubmit={handleSave}>
          <div className="dl-grid-2">
            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-name">Full Name</label>
              <input
                id="prof-name"
                className="dl-input"
                value={form.fullName || ''}
                onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
                disabled={!editing}
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-email">Email Address</label>
              <input id="prof-email" className="dl-input" value={profile?.email || ''} disabled />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-mobile">Mobile Number</label>
              <input
                id="prof-mobile"
                className="dl-input"
                value={form.mobileNumber || ''}
                onChange={(e) => setForm((p) => ({ ...p, mobileNumber: e.target.value }))}
                disabled={!editing}
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-vtype">Vehicle Type</label>
              <select
                id="prof-vtype"
                className="dl-select"
                value={form.vehicleType || 'Motorcycle'}
                onChange={(e) => setForm((p) => ({ ...p, vehicleType: e.target.value }))}
                disabled={!editing}
              >
                <option value="Motorcycle">Motorcycle</option>
                <option value="Electric Scooter">Electric Scooter</option>
                <option value="Bicycle">Bicycle</option>
                <option value="Car / Van">Car / Van</option>
              </select>
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-vnum">Vehicle Number</label>
              <input
                id="prof-vnum"
                className="dl-input"
                value={form.vehicleNumber || ''}
                onChange={(e) => setForm((p) => ({ ...p, vehicleNumber: e.target.value }))}
                disabled={!editing}
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-license">License Number</label>
              <input
                id="prof-license"
                className="dl-input"
                value={form.licenseNumber || ''}
                onChange={(e) => setForm((p) => ({ ...p, licenseNumber: e.target.value }))}
                disabled={!editing}
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-city">City</label>
              <input
                id="prof-city"
                className="dl-input"
                value={form.city || ''}
                onChange={(e) => setForm((p) => ({ ...p, city: e.target.value }))}
                disabled={!editing}
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-zone">Delivery Zone</label>
              <input
                id="prof-zone"
                className="dl-input"
                value={form.deliveryZone || ''}
                onChange={(e) => setForm((p) => ({ ...p, deliveryZone: e.target.value }))}
                disabled={!editing}
              />
            </div>
          </div>

          <div className="dl-field">
            <label className="dl-label" htmlFor="prof-photo">Profile Photo URL (optional)</label>
            <input
              id="prof-photo"
              className="dl-input"
              value={form.profilePhotoUrl || ''}
              onChange={(e) => setForm((p) => ({ ...p, profilePhotoUrl: e.target.value }))}
              placeholder="https://..."
              disabled={!editing}
            />
          </div>

          {editing && (
            <button type="submit" className="dl-btn dl-btn-primary" disabled={saving}>
              <Save size={16} /> {saving ? 'Saving Changes...' : 'Save Changes'}
            </button>
          )}
        </form>
      </div>
    </AppLayout>
  );
}
