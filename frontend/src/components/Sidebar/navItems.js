import {
  LayoutDashboard,
  ClipboardList,
  Navigation,
  Wallet,
  CreditCard,
  History,
  MessageSquareWarning,
  Link2,
  CalendarClock,
  Bell,
  HelpCircle,
  User,
  ShieldCheck,
  Activity,
} from 'lucide-react';

export const NAV_ITEMS = [
  { to: '/dashboard', label: 'Home Dashboard', icon: LayoutDashboard },
  { to: '/assignments', label: 'Assignments', icon: ClipboardList },
  { to: '/tracking', label: 'Order Tracking', icon: Navigation },
  { to: '/earnings', label: 'My Earnings', icon: Wallet },
  { to: '/wallet', label: 'Wallet & Salary', icon: CreditCard },
  { to: '/history', label: 'History & Reviews', icon: History },
  { to: '/complaints', label: 'Complaints & Issues', icon: MessageSquareWarning },
  { to: '/shifts', label: 'My Shifts', icon: CalendarClock },
  { to: '/activity', label: 'Activity Log', icon: Activity },
  { to: '/accounts', label: 'Account Linking', icon: Link2 },
  { to: '/notifications', label: 'Notifications', icon: Bell },
  { to: '/support', label: 'Support', icon: HelpCircle },
  { to: '/profile', label: 'Profile', icon: User },
];

export const ADMIN_NAV_ITEM = { to: '/admin', label: 'Admin Operations', icon: ShieldCheck };
