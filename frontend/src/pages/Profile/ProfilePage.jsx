import { useCallback, useEffect, useRef, useState } from 'react';
import { Camera, RefreshCw, Save, Trash2, Upload, User as UserIcon, X } from 'lucide-react';
import AppLayout from '../../layouts/AppLayout';
import Loading from '../../components/Loading/Loading';
import ProfileAvatar from '../../components/ProfileAvatar/ProfileAvatar';
import { useAuth } from '../../hooks/useAuth';
import { partnerService } from '../../services/partnerService';
import { getErrorMessage } from '../../services/api';
import {
  formatFileSize,
  validatePhoneNumber,
  validateProfilePhotoFile,
} from '../../utils/validators';

function toFormState(data) {
  return {
    fullName: data?.fullName || '',
    mobileNumber: data?.mobileNumber || '',
    vehicleType: data?.vehicleType || 'Motorcycle',
    vehicleNumber: data?.vehicleNumber || '',
    licenseNumber: data?.licenseNumber || '',
    city: data?.city || '',
    deliveryZone: data?.deliveryZone || '',
  };
}

export default function ProfilePage() {
  const { updateLocalUser } = useAuth();
  const fileInputRef = useRef(null);

  const [profile, setProfile] = useState(null);
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState({});
  const [phoneError, setPhoneError] = useState('');
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const [selectedFile, setSelectedFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState('');
  const [uploadingPhoto, setUploadingPhoto] = useState(false);
  const [removingPhoto, setRemovingPhoto] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [photoMessage, setPhotoMessage] = useState('');
  const [photoError, setPhotoError] = useState('');
  const [uploadFailed, setUploadFailed] = useState(false);

  const loadProfile = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      const data = await partnerService.getProfile();
      setProfile(data);
      setForm(toFormState(data));
      updateLocalUser(data);
    } catch (err) {
      setLoadError(getErrorMessage(err, 'Failed to load profile.'));
    } finally {
      setLoading(false);
    }
  }, [updateLocalUser]);

  useEffect(() => {
    loadProfile();
  }, [loadProfile]);

  useEffect(() => {
    return () => {
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl);
      }
    };
  }, [previewUrl]);

  const clearPendingPhoto = () => {
    if (previewUrl) {
      URL.revokeObjectURL(previewUrl);
    }
    setSelectedFile(null);
    setPreviewUrl('');
    setUploadProgress(0);
    setUploadFailed(false);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleFileSelected = async (event) => {
    const file = event.target.files?.[0];
    setPhotoMessage('');
    setPhotoError('');
    setUploadFailed(false);
    if (!file) return;

    const validation = await validateProfilePhotoFile(file);
    if (!validation.valid) {
      clearPendingPhoto();
      setPhotoError(validation.error);
      return;
    }

    if (previewUrl) {
      URL.revokeObjectURL(previewUrl);
    }
    const nextPreview = URL.createObjectURL(file);
    setSelectedFile(file);
    setPreviewUrl(nextPreview);
    setUploadProgress(0);
  };

  const handlePhotoUpload = async () => {
    if (!selectedFile) return;
    setUploadingPhoto(true);
    setPhotoError('');
    setPhotoMessage('');
    setUploadFailed(false);
    setUploadProgress(5);

    try {
      const updated = await partnerService.uploadProfilePhoto(selectedFile, (evt) => {
        if (evt.total) {
          const pct = Math.min(99, Math.round((evt.loaded / evt.total) * 100));
          setUploadProgress(pct);
        }
      });
      setUploadProgress(100);
      setProfile(updated);
      updateLocalUser(updated);
      clearPendingPhoto();
      setPhotoMessage('Profile photo uploaded and saved.');
    } catch (err) {
      setUploadFailed(true);
      setUploadProgress(0);
      setPhotoError(getErrorMessage(err, 'Failed to upload profile photo. Please try again.'));
    } finally {
      setUploadingPhoto(false);
    }
  };

  const handleRemovePhoto = async () => {
    setRemovingPhoto(true);
    setPhotoError('');
    setPhotoMessage('');
    try {
      const updated = await partnerService.deleteProfilePhoto();
      setProfile(updated);
      updateLocalUser(updated);
      clearPendingPhoto();
      setPhotoMessage('Profile photo removed.');
    } catch (err) {
      setPhotoError(getErrorMessage(err, 'Failed to remove profile photo.'));
    } finally {
      setRemovingPhoto(false);
    }
  };

  const handlePhoneChange = (nextValue) => {
    setForm((p) => ({ ...p, mobileNumber: nextValue }));
    if (editing) {
      const check = validatePhoneNumber(nextValue);
      setPhoneError(check.valid ? '' : check.error);
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    const trimmedName = form.fullName?.trim() || '';
    const trimmedVehicleNumber = form.vehicleNumber?.trim() || '';
    const phoneCheck = validatePhoneNumber(form.mobileNumber);

    if (!trimmedName || !trimmedVehicleNumber) {
      setError('Full name and vehicle number are required.');
      return;
    }
    if (!phoneCheck.valid) {
      setPhoneError(phoneCheck.error);
      setError(phoneCheck.error);
      return;
    }

    setPhoneError('');
    setSaving(true);
    try {
      const updated = await partnerService.updateProfile({
        fullName: trimmedName,
        mobileNumber: phoneCheck.value,
        vehicleType: form.vehicleType || 'Motorcycle',
        vehicleNumber: trimmedVehicleNumber,
        licenseNumber: form.licenseNumber?.trim() || '',
        city: form.city?.trim() || '',
        deliveryZone: form.deliveryZone?.trim() || '',
      });
      setProfile(updated);
      setForm(toFormState(updated));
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

  if (loadError && !profile) {
    return (
      <AppLayout title="Profile">
        <div className="dl-card" style={{ maxWidth: '520px', margin: '0 auto', textAlign: 'center', padding: '28px 20px' }}>
          <div className="dl-alert dl-alert-danger" style={{ marginBottom: '16px' }}>
            {loadError}
          </div>
          <button type="button" className="dl-btn dl-btn-primary" onClick={loadProfile}>
            <RefreshCw size={16} /> Retry Loading Profile
          </button>
        </div>
      </AppLayout>
    );
  }

  const hasSavedPhoto = Boolean(profile?.profilePhotoUrl);

  return (
    <AppLayout title="Profile">
      <div className="dl-card" style={{ maxWidth: '720px', margin: '0 auto' }}>
        {/* Header & Partner Identity */}
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: '16px',
            flexWrap: 'wrap',
            paddingBottom: '18px',
            marginBottom: '18px',
            borderBottom: '1px solid var(--dl-border)',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '16px', flexWrap: 'wrap' }}>
            <div style={{ position: 'relative' }}>
              <ProfileAvatar
                fullName={profile?.fullName}
                photoUrl={profile?.profilePhotoUrl}
                previewUrl={previewUrl}
                size={76}
                borderRadius="20px"
                fontSize="1.7rem"
              />
              {previewUrl && (
                <span
                  style={{
                    position: 'absolute',
                    bottom: -6,
                    left: '50%',
                    transform: 'translateX(-50%)',
                    background: 'var(--dl-primary-dark)',
                    color: '#FFFFFF',
                    fontSize: '0.66rem',
                    fontWeight: 700,
                    padding: '2px 7px',
                    borderRadius: '999px',
                    whiteSpace: 'nowrap',
                  }}
                >
                  Preview
                </span>
              )}
            </div>

            <div>
              <h2 style={{ margin: 0, fontSize: '1.22rem' }}>{profile?.fullName}</h2>
              <div style={{ fontSize: '0.84rem', color: 'var(--dl-text-muted)', marginTop: 3 }}>
                {profile?.partnerCode} • ★ {profile?.rating} • {profile?.totalCompletedDeliveries} deliveries
              </div>
              <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', marginTop: '10px' }}>
                <input
                  ref={fileInputRef}
                  id="prof-photo-file"
                  type="file"
                  accept=".jpg,.jpeg,.png,image/jpeg,image/png"
                  onChange={handleFileSelected}
                  style={{ display: 'none' }}
                  aria-label="Select profile photo"
                />
                <button
                  type="button"
                  className="dl-btn dl-btn-secondary dl-btn-sm"
                  onClick={() => fileInputRef.current?.click()}
                  disabled={uploadingPhoto || removingPhoto}
                >
                  <Camera size={15} /> {hasSavedPhoto ? 'Replace Photo' : 'Upload Photo'}
                </button>
                {hasSavedPhoto && (
                  <button
                    type="button"
                    className="dl-btn dl-btn-danger dl-btn-sm"
                    onClick={handleRemovePhoto}
                    disabled={uploadingPhoto || removingPhoto}
                  >
                    <Trash2 size={15} /> {removingPhoto ? 'Removing...' : 'Remove Photo'}
                  </button>
                )}
              </div>
              <div style={{ fontSize: '0.75rem', color: 'var(--dl-text-muted)', marginTop: '6px' }}>
                JPG, JPEG, or PNG • Max 2 MB
              </div>
            </div>
          </div>

          <button
            type="button"
            className="dl-btn dl-btn-secondary dl-btn-sm"
            onClick={() => {
              if (editing) {
                setForm(toFormState(profile));
                setPhoneError('');
              }
              setEditing((v) => !v);
              setMessage('');
              setError('');
            }}
          >
            <UserIcon size={15} /> {editing ? 'Cancel Edit' : 'Edit Profile'}
          </button>
        </div>

        {/* Selected Photo Preview & Upload Controls */}
        {selectedFile && (
          <div
            style={{
              padding: '12px 14px',
              borderRadius: '12px',
              background: 'var(--dl-bg-light)',
              border: '1px solid var(--dl-border)',
              marginBottom: '14px',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px', flexWrap: 'wrap' }}>
              <div style={{ fontSize: '0.85rem' }}>
                <strong>Ready to upload:</strong> {selectedFile.name}{' '}
                <span style={{ color: 'var(--dl-text-muted)' }}>({formatFileSize(selectedFile.size)})</span>
              </div>
              <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="dl-btn dl-btn-primary dl-btn-sm"
                  onClick={handlePhotoUpload}
                  disabled={uploadingPhoto}
                >
                  {uploadingPhoto ? (
                    `Uploading ${uploadProgress}%`
                  ) : uploadFailed ? (
                    <>
                      <RefreshCw size={14} /> Retry Upload
                    </>
                  ) : (
                    <>
                      <Upload size={14} /> Save Photo
                    </>
                  )}
                </button>
                <button
                  type="button"
                  className="dl-btn dl-btn-outline dl-btn-sm"
                  onClick={clearPendingPhoto}
                  disabled={uploadingPhoto}
                >
                  <X size={14} /> Cancel
                </button>
              </div>
            </div>
            {uploadingPhoto && (
              <div
                aria-label="Upload progress"
                style={{
                  marginTop: '10px',
                  height: 6,
                  borderRadius: '999px',
                  background: '#DDE6F0',
                  overflow: 'hidden',
                }}
              >
                <div
                  style={{
                    width: `${uploadProgress}%`,
                    height: '100%',
                    background: 'var(--dl-primary)',
                    transition: 'width 0.15s ease',
                  }}
                />
              </div>
            )}
          </div>
        )}

        {photoMessage && (
          <div className="dl-alert dl-alert-success" style={{ marginBottom: '14px' }}>
            {photoMessage}
          </div>
        )}
        {photoError && (
          <div className="dl-alert dl-alert-danger" role="alert" style={{ marginBottom: '14px' }}>
            {photoError}
          </div>
        )}
        {message && (
          <div className="dl-alert dl-alert-success" style={{ marginBottom: '14px' }}>
            {message}
          </div>
        )}
        {error && (
          <div className="dl-alert dl-alert-danger" role="alert" style={{ marginBottom: '14px' }}>
            {error}
          </div>
        )}

        <form onSubmit={handleSave} noValidate>
          <div className="dl-grid-2">
            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-partner-id">Partner ID (Protected)</label>
              <input id="prof-partner-id" className="dl-input" value={profile?.partnerCode || ''} disabled />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-email">Email Address (Protected)</label>
              <input id="prof-email" className="dl-input" value={profile?.email || ''} disabled />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-name">Full Name</label>
              <input
                id="prof-name"
                className="dl-input"
                value={form.fullName || ''}
                onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
                disabled={!editing}
                required
              />
            </div>

            <div className="dl-field">
              <label className="dl-label" htmlFor="prof-mobile">Phone Number (10 digits)</label>
              <input
                id="prof-mobile"
                className="dl-input"
                type="tel"
                inputMode="numeric"
                placeholder="9876543210"
                value={form.mobileNumber || ''}
                onChange={(e) => handlePhoneChange(e.target.value)}
                disabled={!editing}
                aria-invalid={Boolean(phoneError)}
                required
              />
              {editing && phoneError && (
                <div role="alert" style={{ fontSize: '0.78rem', color: 'var(--dl-danger)', marginTop: 4 }}>
                  {phoneError}
                </div>
              )}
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
                required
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
