import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import ProtectedRoute from '../routes/ProtectedRoute';
import PaginationBar from '../components/PaginationBar/PaginationBar';
import WelcomePage from '../pages/Welcome/WelcomePage';
import LoginPage from '../pages/Login/LoginPage';
import ProfilePage from '../pages/Profile/ProfilePage';
import ComplaintsPage from '../pages/Complaints/ComplaintsPage';
import AdminPage from '../pages/Admin/AdminPage';
import ShiftsPage from '../pages/Shifts/ShiftsPage';
import OrderTrackingPage from '../pages/OrderTracking/OrderTrackingPage';
import AppLayout from '../layouts/AppLayout';
import { partnerService } from '../services/partnerService';
import { orderService } from '../services/orderService';
import { canCancelOrder, getNextOrderAction, formatCurrency } from '../utils/formatters';
import {
  validatePasswordStrength,
  validatePhoneNumber,
  validateProfilePhotoFile,
  MAX_PROFILE_PHOTO_BYTES,
} from '../utils/validators';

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
    expect(canCancelOrder('ACCEPTED')).toBe(true);
    expect(canCancelOrder('IN_TRANSIT')).toBe(true);
    expect(canCancelOrder('ARRIVED_AT_DROPOFF')).toBe(false);
    expect(canCancelOrder('DELIVERED')).toBe(false);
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

  it('validates strong passwords and PaginationBar controls', () => {
    expect(validatePasswordStrength('short1').valid).toBe(false);
    expect(validatePasswordStrength('lowercase1').valid).toBe(false);
    expect(validatePasswordStrength('NoDigitsHere').valid).toBe(false);
    expect(validatePasswordStrength('StrongPass1').valid).toBe(true);

    const onPageChange = vi.fn();
    render(<PaginationBar page={0} totalPages={3} totalElements={25} onPageChange={onPageChange} />);
    expect(screen.getByRole('button', { name: /previous/i })).toBeDisabled();
    fireEvent.click(screen.getByRole('button', { name: /next/i }));
    expect(onPageChange).toHaveBeenCalledWith(1);
  });

  it('hides admin escalation controls from PARTNER role on ComplaintsPage', async () => {
    localStorage.setItem(
      'deliverylog_auth',
      JSON.stringify({
        accessToken: 'fake-token',
        user: { partnerId: 1, fullName: 'Arjun', role: 'PARTNER', partnerCode: 'DL-IND-1042' },
      })
    );
    vi.spyOn(partnerService, 'getNotifications').mockResolvedValue({ unreadCount: 0 });
    vi.spyOn(partnerService, 'getProblemCatalog').mockResolvedValue([]);
    vi.spyOn(orderService, 'getHistory').mockResolvedValue({ content: [] });
    vi.spyOn(partnerService, 'getComplaints').mockResolvedValue([
      {
        id: 10,
        complaintNumber: 'CMP-TEST-1',
        problemName: 'Missing Items',
        category: 'Order Issues',
        customerName: 'Sneha',
        description: 'Missing item',
        workflowStage: 'CUSTOMER_RAISED',
        salaryImpactType: 'PENALTY',
        salaryImpactAmount: 30,
        createdAt: new Date().toISOString(),
        messages: [],
      },
    ]);

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/complaints']}>
          <ComplaintsPage />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(await screen.findByText(/operations review in progress/i)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /run company analysis/i })).not.toBeInTheDocument();
  });

  it('allows ADMIN to issue a single-use password reset token on AdminPage Partners tab', async () => {
    localStorage.setItem(
      'deliverylog_auth',
      JSON.stringify({
        accessToken: 'fake-admin-token',
        user: { partnerId: 99, fullName: 'Operations Admin', role: 'ADMIN', partnerCode: 'DL-ADM-0001' },
      })
    );
    const samplePartner = {
      userId: 7,
      partnerId: 7,
      partnerCode: 'DL-IND-1042',
      fullName: 'Arjun Sharma',
      email: 'arjun.sharma@deliverylog.demo',
      role: 'PARTNER',
      active: true,
      city: 'Bengaluru',
      deliveryZone: 'Indiranagar',
      vehicleType: 'Electric Scooter',
      vehicleNumber: 'KA-01-EV-4829',
      availabilityStatus: 'ONLINE',
      rating: 4.92,
      totalCompletedDeliveries: 3,
    };
    vi.spyOn(partnerService, 'getNotifications').mockResolvedValue({ unreadCount: 0 });
    vi.spyOn(partnerService, 'adminGetOverview').mockResolvedValue({
      totalPartners: 1,
      onlinePartners: 1,
      onDeliveryPartners: 0,
      offlinePartners: 0,
      pendingAssignments: 0,
      activeOrders: 0,
      deliveredOrdersTotal: 3,
      escalatedComplaints: 0,
      openSupportTickets: 0,
      todaysFleetEarnings: 0,
    });
    vi.spyOn(partnerService, 'adminGetOrders').mockResolvedValue({ content: [], page: 0, totalPages: 0, totalElements: 0 });
    vi.spyOn(partnerService, 'adminGetComplaints').mockResolvedValue([]);
    vi.spyOn(partnerService, 'adminGetSupportTickets').mockResolvedValue([]);
    vi.spyOn(partnerService, 'adminGetPartners').mockResolvedValue([samplePartner]);
    vi.spyOn(partnerService, 'adminSearchPartners').mockResolvedValue({
      content: [samplePartner],
      page: 0,
      totalPages: 1,
      totalElements: 1,
    });
    vi.spyOn(partnerService, 'adminGetShifts').mockResolvedValue({ content: [], page: 0, totalPages: 0, totalElements: 0 });
    vi.spyOn(partnerService, 'adminGetAttendance').mockResolvedValue({
      content: [
        {
          id: 5,
          partnerId: 7,
          partnerCode: 'DL-IND-1042',
          partnerName: 'Arjun Sharma',
          attendanceDate: '2026-12-04',
          checkInAt: new Date().toISOString(),
          checkOutAt: null,
          adherenceStatus: 'ON_TIME',
          workedMinutes: 0,
        },
      ],
      page: 0,
      totalPages: 1,
      totalElements: 1,
    });
    vi.spyOn(partnerService, 'adminGetPayouts').mockResolvedValue({
      content: [
        {
          id: 12,
          partnerId: 7,
          partnerCode: 'DL-IND-1042',
          partnerName: 'Arjun Sharma',
          payoutReference: 'PAY-2026-W48',
          periodStart: '2026-11-28',
          periodEnd: '2026-12-04',
          totalAmount: 355,
          payoutStatus: 'PROCESSING',
          paymentMethod: 'UPI / Bank Transfer',
          paidAt: null,
        },
      ],
      page: 0,
      totalPages: 1,
      totalElements: 1,
    });
    const settleSpy = vi.spyOn(partnerService, 'adminSettlePayout').mockResolvedValue({
      id: 12,
      payoutReference: 'PAY-2026-W48',
      payoutStatus: 'PAID',
    });
    vi.spyOn(partnerService, 'adminGetAnalytics').mockResolvedValue({
      period: 'WEEKLY',
      deliveredCount: 3,
      completionRatePct: 100,
      onTimeRatePct: 100,
      totalEarnings: 350,
      cancellationRatePct: 0,
      cancelledOrRejectedCount: 0,
    });
    vi.spyOn(partnerService, 'adminGetAuditLogs').mockResolvedValue({ content: [], page: 0, totalPages: 0, totalElements: 0 });

    const resetSpy = vi.spyOn(partnerService, 'adminIssueResetToken').mockResolvedValue({
      resetToken: 'reset-tok-xyz-123',
      expiresAt: new Date(Date.now() + 900000).toISOString(),
      message: 'Single-use password reset token generated',
    });

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/admin']}>
          <AdminPage />
        </MemoryRouter>
      </AuthProvider>
    );

    const partnersTab = await screen.findByRole('button', { name: /partners \(1\)/i });
    fireEvent.click(partnersTab);

    const issueBtn = await screen.findByRole('button', { name: /issue reset token/i });
    fireEvent.click(issueBtn);

    expect(resetSpy).toHaveBeenCalledWith(7);
    expect(await screen.findByTestId('reset-token-7')).toHaveTextContent('reset-tok-xyz-123');
    expect(screen.getByRole('button', { name: /suspend account/i })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /attendance \(1\)/i }));
    expect(await screen.findByText(/fleet daily attendance/i)).toBeInTheDocument();
    expect(screen.getByText(/DL-IND-1042/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /payouts \(1\)/i }));
    const markPaidBtn = await screen.findByRole('button', { name: /mark paid/i });
    fireEvent.click(markPaidBtn);
    await waitFor(() => expect(settleSpy).toHaveBeenCalledWith(12));
  });

  it('supports Attendance Check-In on ShiftsPage', async () => {
    localStorage.setItem(
      'deliverylog_auth',
      JSON.stringify({
        accessToken: 'fake-token',
        user: { partnerId: 1, fullName: 'Arjun', role: 'PARTNER', partnerCode: 'DL-IND-1042' },
      })
    );
    vi.spyOn(partnerService, 'getNotifications').mockResolvedValue({ unreadCount: 0 });
    vi.spyOn(partnerService, 'getShifts').mockResolvedValue([]);
    vi.spyOn(partnerService, 'getAttendance').mockResolvedValue({
      content: [],
      summary: { totalRecords: 0, onTimeDays: 0, lateDays: 0, adherencePct: 100, totalWorkedMinutes: 0, currentlyCheckedIn: false },
    });
    const checkInSpy = vi.spyOn(partnerService, 'checkInAttendance').mockResolvedValue({
      id: 1,
      adherenceStatus: 'ON_TIME',
      workedMinutes: 0,
    });
    const profileSpy = vi.spyOn(partnerService, 'getProfile').mockResolvedValue({ partnerId: 1, role: 'PARTNER' });

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/shifts']}>
          <ShiftsPage />
        </MemoryRouter>
      </AuthProvider>
    );

    const checkInBtn = await screen.findByRole('button', { name: /check in today/i });
    fireEvent.click(checkInBtn);
    expect(await screen.findByText(/attendance checked in \(ON_TIME\)/i)).toBeInTheDocument();
    await waitFor(() => expect(profileSpy).toHaveBeenCalled());
    expect(checkInSpy).toHaveBeenCalled();
  });

  it('allows cancelling an active pre-dropoff order via OrderTrackingPage modal', async () => {
    localStorage.setItem(
      'deliverylog_auth',
      JSON.stringify({
        accessToken: 'fake-token',
        user: { partnerId: 1, fullName: 'Arjun', role: 'PARTNER', partnerCode: 'DL-IND-1042' },
      })
    );
    const activeOrder = {
      id: 22,
      orderCode: 'DL-ZMT-22',
      platform: 'ZOMATO',
      status: 'ACCEPTED',
      pickupName: 'MTR 1924',
      customerName: 'Asha',
      customerPhone: '9876543210',
      itemCount: 1,
      orderItemsSummary: 'Masala Dosa',
      orderValue: 220,
      estimatedEarnings: 55,
      proofRequired: true,
    };
    vi.spyOn(partnerService, 'getNotifications').mockResolvedValue({ unreadCount: 0 });
    vi.spyOn(orderService, 'getActiveOrders').mockResolvedValueOnce([activeOrder]).mockResolvedValueOnce([]);
    vi.spyOn(orderService, 'getTracking').mockResolvedValue({
      order: activeOrder,
      trackingMode: 'DEMO',
      routeHistory: [],
    });
    const updateStatusSpy = vi.spyOn(orderService, 'updateStatus').mockResolvedValue({
      order: { ...activeOrder, status: 'CANCELLED' },
    });
    const profileRefreshSpy = vi.spyOn(partnerService, 'getProfile').mockResolvedValue({
      partnerId: 1,
      role: 'PARTNER',
      availabilityStatus: 'ONLINE',
    });

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/tracking/22']}>
          <Routes>
            <Route path="/tracking/:orderId" element={<OrderTrackingPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    const cancelBtn = await screen.findByRole('button', { name: /cancel active order/i });
    fireEvent.click(cancelBtn);
    fireEvent.change(screen.getByLabelText(/cancellation reason/i), {
      target: { value: 'Customer requested cancellation before pickup' },
    });
    fireEvent.click(screen.getByRole('button', { name: /confirm order cancellation/i }));

    await waitFor(() =>
      expect(updateStatusSpy).toHaveBeenCalledWith(22, {
        targetStatus: 'CANCELLED',
        note: 'Customer requested cancellation before pickup',
      })
    );
    await waitFor(() => expect(profileRefreshSpy).toHaveBeenCalled());
  });

  it('displays Offline Banner in AppLayout when network disconnects', async () => {
    localStorage.setItem(
      'deliverylog_auth',
      JSON.stringify({
        accessToken: 'fake-token',
        user: { partnerId: 1, fullName: 'Arjun', role: 'PARTNER', partnerCode: 'DL-IND-1042' },
      })
    );
    vi.spyOn(partnerService, 'getNotifications').mockResolvedValue({ unreadCount: 0 });

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/dashboard']}>
          <AppLayout title="Test Shell">
            <div>Shell Content</div>
          </AppLayout>
        </MemoryRouter>
      </AuthProvider>
    );
    fireEvent(window, new Event('offline'));
    expect(await screen.findByRole('status')).toHaveTextContent(/you appear to be offline/i);
  });
});
