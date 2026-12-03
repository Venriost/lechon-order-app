const php = new Intl.NumberFormat('en-PH', { style: 'currency', currency: 'PHP' })

export function money(value) {
  if (value === null || value === undefined || value === '') return '—'
  return php.format(Number(value))
}

export function dateTime(iso) {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('en-PH', {
    dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Manila',
  }).format(new Date(iso))
}

// deliveryDate is "YYYY-MM-DD", deliveryTime is "HH:mm[:ss]" (Asia/Manila local values)
export function deliverySlot(date, time) {
  if (!date) return '—'
  const d = new Date(`${date}T00:00:00`)
  const day = new Intl.DateTimeFormat('en-PH', { dateStyle: 'full' }).format(d)
  const [h = '0', m = '00'] = String(time || '').split(':')
  const t = new Date(2000, 0, 1, Number(h), Number(m))
  const clock = new Intl.DateTimeFormat('en-PH', { hour: 'numeric', minute: '2-digit' }).format(t)
  return `${day}, ${clock}`
}

// Earliest delivery date the form suggests: today in Manila + 2 days.
// This is only a hint for the date picker. The server checks the real 48-hour rule.
export function earliestDeliveryDate() {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Manila', year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(new Date())
  const d = new Date(`${parts}T00:00:00Z`)
  d.setUTCDate(d.getUTCDate() + 2)
  return d.toISOString().slice(0, 10)
}

// Latest delivery date the form suggests: today in Manila + `months` calendar months (clamped to month end, like the server).
// This is only a hint for the date picker. The server checks the real limit.
export function latestDeliveryDate(months) {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Manila', year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(new Date())
  const [y, m, day] = parts.split('-').map(Number)
  const lastDay = new Date(Date.UTC(y, m - 1 + months + 1, 0)).getUTCDate()
  return new Date(Date.UTC(y, m - 1 + months, Math.min(day, lastDay))).toISOString().slice(0, 10)
}

// Must match the @Max on OrderItemRequest.quantity in the backend.
export const MAX_QTY_PER_ITEM = 100

export const ORDER_FLOW = ['PENDING', 'CONFIRMED', 'PREPARING', 'READY_FOR_DELIVERY', 'OUT_FOR_DELIVERY', 'DELIVERED']

export const ORDER_LABEL = {
  PENDING: 'Pending',
  CONFIRMED: 'Confirmed',
  PREPARING: 'Preparing',
  READY_FOR_DELIVERY: 'Ready for delivery',
  OUT_FOR_DELIVERY: 'Out for delivery',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
}

// Mirrors the transitions documented in the backend (AdminOrderController).
// Used only to decide which buttons to show; the server still validates every change.
export const NEXT_STATUSES = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PREPARING', 'CANCELLED'],
  PREPARING: ['READY_FOR_DELIVERY', 'CANCELLED'],
  READY_FOR_DELIVERY: ['OUT_FOR_DELIVERY'],
  OUT_FOR_DELIVERY: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: [],
}

export const PAYMENT_METHOD_LABEL = {
  CASH_ON_DELIVERY: 'Cash on delivery',
  MOCK_ONLINE_PAYMENT: 'Online payment (simulated)',
}

export const PAYMENT_STATUS_LABEL = {
  UNPAID: 'Unpaid',
  PENDING: 'Payment pending',
  PAID: 'Paid',
  FAILED: 'Payment failed',
  REFUNDED: 'Refunded',
}

export const VERIFICATION_LABEL = {
  PENDING: 'Under review',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
}

export function isImageUrl(ref) {
  return typeof ref === 'string' && /^(https?:\/\/|\/)/i.test(ref.trim())
}
