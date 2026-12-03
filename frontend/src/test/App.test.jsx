import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import ProtectedRoute from '../routes/ProtectedRoute';
import WelcomePage from '../pages/Welcome/WelcomePage';
import LoginPage from '../pages/Login/LoginPage';
import { getNextOrderAction, formatCurrency } from '../utils/formatters';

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
});
