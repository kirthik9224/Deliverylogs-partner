import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './routes/ProtectedRoute';
import SplashPage from './pages/Splash/SplashPage';
import WelcomePage from './pages/Welcome/WelcomePage';
import LoginPage from './pages/Login/LoginPage';
import RegisterPage from './pages/Register/RegisterPage';
import DashboardPage from './pages/Dashboard/DashboardPage';
import OrderAssignmentPage from './pages/OrderAssignment/OrderAssignmentPage';
import OrderTrackingPage from './pages/OrderTracking/OrderTrackingPage';
import AccountsPage from './pages/Accounts/AccountsPage';
import ProfilePage from './pages/Profile/ProfilePage';
import ShiftsPage from './pages/Shifts/ShiftsPage';
import EarningsPage from './pages/Earnings/EarningsPage';
import HistoryPage from './pages/History/HistoryPage';
import SupportPage from './pages/Support/SupportPage';
import NotificationsPage from './pages/Notifications/NotificationsPage';
import WalletPage from './pages/Wallet/WalletPage';
import ComplaintsPage from './pages/Complaints/ComplaintsPage';
import AdminPage from './pages/Admin/AdminPage';
import ActivityPage from './pages/Activity/ActivityPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter
        basename={import.meta.env.BASE_URL}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <Routes>
          <Route path="/" element={<SplashPage />} />
          <Route path="/welcome" element={<WelcomePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          <Route element={<ProtectedRoute />}>
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/assignments" element={<OrderAssignmentPage />} />
            <Route path="/tracking" element={<OrderTrackingPage />} />
            <Route path="/tracking/:orderId" element={<OrderTrackingPage />} />
            <Route path="/accounts" element={<AccountsPage />} />
            <Route path="/profile" element={<ProfilePage />} />
            <Route path="/shifts" element={<ShiftsPage />} />
            <Route path="/activity" element={<ActivityPage />} />
            <Route path="/earnings" element={<EarningsPage />} />
            <Route path="/wallet" element={<WalletPage />} />
            <Route path="/history" element={<HistoryPage />} />
            <Route path="/complaints" element={<ComplaintsPage />} />
            <Route path="/support" element={<SupportPage />} />
            <Route path="/notifications" element={<NotificationsPage />} />
            <Route path="/admin" element={<AdminPage />} />
          </Route>

          <Route path="*" element={<Navigate to="/welcome" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
