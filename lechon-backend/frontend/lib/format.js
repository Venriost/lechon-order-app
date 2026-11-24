export const peso = (n) => (n == null ? '-' : '₱' + Number(n).toLocaleString('en-PH', { minimumFractionDigits: 2, maximumFractionDigits: 2 }));

/** Earliest allowed delivery date (YYYY-MM-DD): today in Asia/Manila + 2 days. Mirrors the backend and database rule. */
export function minDeliveryDate() {
  const today = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Manila' }).format(new Date());
  const d = new Date(today + 'T00:00:00Z');
  d.setUTCDate(d.getUTCDate() + 2);
  return d.toISOString().slice(0, 10);
}

export const TIME_MIN = '05:00';
export const TIME_MAX = '21:00';

export const STATUS_LABEL = {
  pending_review: 'Waiting for quote', quoted: 'Quote ready', accepted: 'Quote accepted', declined: 'Quote declined',
  expired: 'Quote expired', paid: 'Paid (simulated)', out_for_delivery: 'Out for delivery', delivered: 'Delivered', completed: 'Received',
};
export const FLOW = ['pending_review', 'quoted', 'accepted', 'paid', 'out_for_delivery', 'delivered', 'completed'];

export const fmtDate = (s) => (s ? new Date(s).toLocaleString('en-PH', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Manila' }) : '-');
export const fmtTime = (t) => {
  if (!t) return '';
  const [h, m] = t.split(':').map(Number);
  return `${((h + 11) % 12) + 1}:${String(m).padStart(2, '0')} ${h < 12 ? 'AM' : 'PM'}`;
};
