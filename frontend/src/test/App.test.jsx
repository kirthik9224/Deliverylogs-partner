import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import ProtectedRoute from '../routes/ProtectedRoute';
import WelcomePage from '../pages/Welcome/WelcomePage';
import LoginPage from '../pages/Login/LoginPage';
import ProfilePage from '../pages/Profile/ProfilePage';
import { partnerService } from '../services/partnerService';
import { getNextOrderAction, formatCurrency } from '../utils/formatters';
import { validatePhoneNumber, validateProfilePhotoFile, MAX_PROFILE_PHOTO_BYTES } from '../utils/validators';

describe('DeliveryLog Frontend', () => {
  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    vi.restoreAllMocks();
  });

  it('renders Welcome screen with Let\'s Track CTA and branding', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/welcome']}>
          <Routes>
            <Route path="/welcome" element={<WelcomePage />} />
            <Route path="/login" element={<LoginPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('DeliveryLog')).toBeInTheDocument();
    const cta = screen.getByRole('button', { name: /let's track/i });
    expect(cta).toBeInTheDocument();
    fireEvent.click(cta);
    expect(screen.getByText(/sign in to deliverylog/i)).toBeInTheDocument();
  });

  it('validates Login form empty fields and toggles password visibility', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/login']}>
          <LoginPage />
        </MemoryRouter>
      </AuthProvider>
    );

    fireEvent.click(screen.getByRole('button', { name: /^login$/i }));
    expect(screen.getByRole('alert')).toHaveTextContent(/email or mobile number/i);

    const passwordInput = screen.getByLabelText(/^password$/i);
    expect(passwordInput).toHaveAttribute('type', 'password');
    fireEvent.click(screen.getByRole('button', { name: /show password/i }));
    expect(passwordInput).toHaveAttribute('type', 'text');
  });

  it('redirects unauthenticated users away from protected routes', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/dashboard']}>
          <Routes>
            <Route path="/login" element={<div>Login Screen Target</div>} />
            <Route element={<ProtectedRoute />}>
              <Route path="/dashboard" element={<div>Protected Dashboard</div>} />
            </Route>
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('Login Screen Target')).toBeInTheDocument();
  });

  it('enforces state-driven order action progression and currency formatting', () => {
    expect(getNextOrderAction('ACCEPTED')?.targetStatus).toBe('NAVIGATING_TO_PICKUP');
    expect(getNextOrderAction('NAVIGATING_TO_PICKUP')?.targetStatus).toBe('ARRIVED_AT_PICKUP');
    expect(getNextOrderAction('ARRIVED_AT_PICKUP')?.targetStatus).toBe('PICKUP_CONFIRMED');
    expect(getNextOrderAction('PICKUP_CONFIRMED')?.targetStatus).toBe('IN_TRANSIT');
    expect(getNextOrderAction('IN_TRANSIT')?.targetStatus).toBe('ARRIVED_AT_DROPOFF');
    expect(getNextOrderAction('ARRIVED_AT_DROPOFF')?.targetStatus).toBe('DELIVERED');
    expect(getNextOrderAction('DELIVERED')).toBeNull();
    expect(formatCurrency(125)).toBe('₹125');
  });

  it('validates 10-digit numeric phone numbers strictly and handles outer spaces', () => {
    expect(validatePhoneNumber('9876543210')).toEqual({ valid: true, value: '9876543210', error: '' });
    expect(validatePhoneNumber('  9876543210  ')).toEqual({ valid: true, value: '9876543210', error: '' });

    expect(validatePhoneNumber('987654321').valid).toBe(false);
    expect(validatePhoneNumber('98765432101').valid).toBe(false);
    expect(validatePhoneNumber('98765abc10').valid).toBe(false);
    expect(validatePhoneNumber('98765@3210').valid).toBe(false);
    expect(validatePhoneNumber('98765 3210').valid).toBe(false);
    expect(validatePhoneNumber('').valid).toBe(false);
  });

  it('validates real JPEG/PNG magic bytes and enforces 2 MB limit for profile photos', async () => {
    const validPng = new File(
      [new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00])],
      'avatar.png',
      { type: 'image/png' }
    );
    expect(await validateProfilePhotoFile(validPng)).toEqual({
      valid: true,
      error: '',
      mimeType: 'image/png',
    });

    const validJpg = new File([new Uint8Array([0xff, 0xd8, 0xff, 0xe0])], 'photo.jpg', {
      type: 'image/jpeg',
    });
    expect(await validateProfilePhotoFile(validJpg)).toEqual({
      valid: true,
      error: '',
      mimeType: 'image/jpeg',
    });

    const spoofedPng = new File(['not-an-image'], 'fake.png', { type: 'image/png' });
    expect((await validateProfilePhotoFile(spoofedPng)).valid).toBe(false);

    const tooLarge = new File([new Uint8Array(MAX_PROFILE_PHOTO_BYTES + 10)], 'large.png', {
      type: 'image/png',
    });
    expect((await validateProfilePhotoFile(tooLarge)).valid).toBe(false);
  });

  it('renders Profile upload control and rejects invalid phone number before API call', async () => {
    vi.spyOn(partnerService, 'getNotifications').mockResolvedValue({ unreadCount: 0 });
    vi.spyOn(partnerService, 'getProfile').mockResolvedValue({
      userId: 1,
      partnerId: 1,
      partnerCode: 'DL-IND-1042',
      fullName: 'Arjun Sharma',
      email: 'arjun.sharma@deliverylog.demo',
      mobileNumber: '9876543210',
      vehicleType: 'Electric Scooter',
      vehicleNumber: 'KA-01-EV-4829',
      licenseNumber: 'KA01-2023-0098412',
      city: 'Bengaluru',
      deliveryZone: 'Indiranagar',
      availabilityStatus: 'ONLINE',
      rating: 4.92,
      totalCompletedDeliveries: 3,
      profilePhotoUrl: null,
    });
    const updateSpy = vi.spyOn(partnerService, 'updateProfile');

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/profile']}>
          <ProfilePage />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(await screen.findByRole('button', { name: /upload photo/i })).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /edit profile/i }));
    fireEvent.change(screen.getByLabelText(/phone number/i), { target: { value: '98765@3210' } });
    fireEvent.click(screen.getByRole('button', { name: /save changes/i }));

    expect(screen.getAllByRole('alert').length).toBeGreaterThan(0);
    expect(updateSpy).not.toHaveBeenCalled();
  });
});
