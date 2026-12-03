import { useEffect, useState } from 'react';
import { partnerService } from '../../services/partnerService';

/**
 * Renders the authenticated partner's stored photo via JWT-protected fetch
 * (or a local preview URL before upload), falling back to an initial avatar.
 */
export default function ProfileAvatar({
  fullName,
  photoUrl,
  previewUrl,
  size = 64,
  borderRadius = '18px',
  fontSize = '1.5rem',
}) {
  const [objectUrl, setObjectUrl] = useState('');
  const [failed, setFailed] = useState(false);

  const isBackendProtectedPhoto = Boolean(photoUrl && photoUrl.startsWith('/api/profile/photo'));

  useEffect(() => {
    if (previewUrl || !isBackendProtectedPhoto) {
      setObjectUrl('');
      setFailed(false);
      return undefined;
    }

    let cancelled = false;
    let activeBlobUrl = '';

    partnerService
      .getProfilePhotoBlob()
      .then((blob) => {
        if (cancelled) return;
        activeBlobUrl = URL.createObjectURL(blob);
        setObjectUrl(activeBlobUrl);
        setFailed(false);
      })
      .catch(() => {
        if (!cancelled) {
          setObjectUrl('');
          setFailed(true);
        }
      });

    return () => {
      cancelled = true;
      if (activeBlobUrl) {
        URL.revokeObjectURL(activeBlobUrl);
      }
    };
  }, [photoUrl, previewUrl, isBackendProtectedPhoto]);

  const resolvedSrc = previewUrl || (isBackendProtectedPhoto ? objectUrl : photoUrl) || '';
  const initial = (fullName || 'P').trim().charAt(0).toUpperCase();

  if (resolvedSrc && !failed) {
    return (
      <img
        src={resolvedSrc}
        alt={fullName || 'Delivery partner avatar'}
        onError={() => setFailed(true)}
        style={{
          width: size,
          height: size,
          borderRadius,
          objectFit: 'cover',
          border: '1px solid var(--dl-border)',
          flexShrink: 0,
        }}
      />
    );
  }

  return (
    <div
      aria-label={fullName || 'Default partner avatar'}
      style={{
        width: size,
        height: size,
        borderRadius,
        background: 'var(--dl-primary)',
        color: '#FFFFFF',
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        fontSize,
        fontWeight: 700,
        flexShrink: 0,
      }}
    >
      {initial}
    </div>
  );
}
