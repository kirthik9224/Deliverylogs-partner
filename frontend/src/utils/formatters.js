export function formatCurrency(value, withSymbol = true) {
  const num = Number(value || 0);
  const formatted = num.toLocaleString('en-IN', {
    minimumFractionDigits: num % 1 === 0 ? 0 : 2,
    maximumFractionDigits: 2,
  });
  return withSymbol ? `₹${formatted}` : formatted;
}

export function formatDateTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatDateOnly(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export function formatStatusLabel(status) {
  if (!status) return '';
  return status.replace(/_/g, ' ');
}

export function getStatusBadgeClass(status) {
  switch (status) {
    case 'DELIVERED':
    case 'CONNECTED':
    case 'PAID':
    case 'COMPLETED':
    case 'RESOLVED':
      return 'dl-badge-success';
    case 'REJECTED':
    case 'CANCELLED':
    case 'DISCONNECTED':
    case 'MISSED':
      return 'dl-badge-danger';
    case 'ASSIGNED':
    case 'PENDING':
    case 'PROCESSING':
    case 'OPEN':
      return 'dl-badge-warning';
    default:
      return 'dl-badge-primary';
  }
}

export function getPlatformMeta(platform) {
  switch (platform) {
    case 'ZOMATO':
      return { label: 'Zomato', bg: '#FDECEC', color: '#B42318', short: 'Z' };
    case 'SWIGGY':
      return { label: 'Swiggy', bg: '#FFF3E6', color: '#C25E00', short: 'S' };
    case 'AMAZON':
      return { label: 'Amazon', bg: '#EAF4FA', color: '#1B5E8A', short: 'A' };
    default:
      return { label: platform || 'Platform', bg: '#EAF1F6', color: '#355C7D', short: 'D' };
  }
}

export const ORDER_LIFECYCLE_STEPS = [
  'ASSIGNED',
  'ACCEPTED',
  'NAVIGATING_TO_PICKUP',
  'ARRIVED_AT_PICKUP',
  'PICKUP_CONFIRMED',
  'IN_TRANSIT',
  'ARRIVED_AT_DROPOFF',
  'DELIVERED',
];

export function getNextOrderAction(status) {
  switch (status) {
    case 'ACCEPTED':
      return { targetStatus: 'NAVIGATING_TO_PICKUP', label: 'Navigate to Pickup' };
    case 'NAVIGATING_TO_PICKUP':
      return { targetStatus: 'ARRIVED_AT_PICKUP', label: 'Arrived at Pickup' };
    case 'ARRIVED_AT_PICKUP':
      return { targetStatus: 'PICKUP_CONFIRMED', label: 'Confirm Pickup' };
    case 'PICKUP_CONFIRMED':
      return { targetStatus: 'IN_TRANSIT', label: 'Navigate to Drop-off' };
    case 'IN_TRANSIT':
      return { targetStatus: 'ARRIVED_AT_DROPOFF', label: 'Arrived at Drop-off' };
    case 'ARRIVED_AT_DROPOFF':
      return { targetStatus: 'DELIVERED', label: 'Complete Delivery' };
    default:
      return null;
  }
}

export function canCancelOrder(status) {
  return [
    'ACCEPTED',
    'NAVIGATING_TO_PICKUP',
    'ARRIVED_AT_PICKUP',
    'PICKUP_CONFIRMED',
    'IN_TRANSIT',
  ].includes(status);
}

export function downloadBlobFile(blob, filename) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
