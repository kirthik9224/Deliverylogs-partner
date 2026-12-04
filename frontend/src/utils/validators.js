export const MAX_PROFILE_PHOTO_BYTES = 2 * 1024 * 1024; // 2 MB

/**
 * Validates and normalizes partner phone numbers.
 * Outer whitespace is trimmed; internal spaces, letters, or symbols are rejected.
 */
export function validatePhoneNumber(rawValue) {
  const trimmed = String(rawValue ?? '').trim();
  if (!trimmed) {
    return {
      valid: false,
      value: '',
      error: 'Phone number is required.',
    };
  }
  if (/[^0-9]/.test(trimmed)) {
    return {
      valid: false,
      value: trimmed,
      error: 'Phone number must contain numeric digits only (no letters, spaces, or special characters).',
    };
  }
  if (trimmed.length !== 10) {
    return {
      valid: false,
      value: trimmed,
      error: 'Phone number must be exactly 10 digits.',
    };
  }
  return {
    valid: true,
    value: trimmed,
    error: '',
  };
}

/**
 * Requires 8-100 characters including uppercase, lowercase, and numeric digits.
 */
export function validatePasswordStrength(password) {
  const value = String(password ?? '');
  if (!value) {
    return { valid: false, error: 'Password is required.' };
  }
  if (value.length < 8 || value.length > 100) {
    return { valid: false, error: 'Password must be between 8 and 100 characters.' };
  }
  if (!/[A-Z]/.test(value) || !/[a-z]/.test(value) || !/\d/.test(value)) {
    return {
      valid: false,
      error: 'Password must include at least one uppercase letter, one lowercase letter, and one number.',
    };
  }
  return { valid: true, error: '' };
}

function readBytes(file, length) {
  const slice = file.slice(0, length);
  if (typeof slice.arrayBuffer === 'function') {
    return slice.arrayBuffer().then((buf) => new Uint8Array(buf));
  }
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(new Uint8Array(reader.result));
    reader.onerror = () => reject(new Error('Could not read file header'));
    reader.readAsArrayBuffer(slice);
  });
}

function isJpegHeader(bytes) {
  return bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff;
}

function isPngHeader(bytes) {
  return (
    bytes.length >= 8 &&
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  );
}

/**
 * Validates file presence, size limit (2 MB), and real JPEG/PNG magic bytes.
 */
export async function validateProfilePhotoFile(file) {
  if (!file) {
    return { valid: false, error: 'Please select an image file.', mimeType: '' };
  }
  if (file.size <= 0) {
    return { valid: false, error: 'Selected image file is empty.', mimeType: '' };
  }
  if (file.size > MAX_PROFILE_PHOTO_BYTES) {
    return { valid: false, error: 'Profile photo must be 2 MB or smaller.', mimeType: '' };
  }

  let bytes;
  try {
    bytes = await readBytes(file, 8);
  } catch {
    return { valid: false, error: 'Unable to read the selected image file.', mimeType: '' };
  }

  if (isJpegHeader(bytes)) {
    return { valid: true, error: '', mimeType: 'image/jpeg' };
  }
  if (isPngHeader(bytes)) {
    return { valid: true, error: '', mimeType: 'image/png' };
  }

  return {
    valid: false,
    error: 'Invalid image file. Only genuine JPG, JPEG, or PNG images are allowed.',
    mimeType: '',
  };
}

export function formatFileSize(bytes) {
  if (!bytes || bytes <= 0) return '0 KB';
  if (bytes < 1024 * 1024) {
    return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  }
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}
