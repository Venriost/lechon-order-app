import { useEffect, useRef } from 'react'

const buttonStyles = {
  primary: 'bg-lacquer text-white hover:bg-lacquer-dark disabled:bg-lacquer/50',
  gold: 'bg-gold text-ink hover:brightness-95 disabled:opacity-50',
  outline: 'border-2 border-ink/25 bg-white text-ink hover:border-ink/60 disabled:opacity-50',
  danger: 'border-2 border-lacquer bg-white text-lacquer hover:bg-lacquer hover:text-white disabled:opacity-50',
  ghost: 'text-ink hover:bg-leaf-soft disabled:opacity-50',
}

export function Button({ variant = 'primary', size = 'md', busy = false, className = '', children, ...rest }) {
  const pad = size === 'sm' ? 'px-3 py-1.5 text-sm' : size === 'lg' ? 'px-6 py-3 text-base' : 'px-4 py-2.5 text-sm'
  return (
    <button
      {...rest}
      disabled={rest.disabled || busy}
      className={`inline-flex items-center justify-center gap-2 rounded-xl font-bold transition-colors ${pad} ${buttonStyles[variant]} ${className}`}
    >
      {busy && <Spinner className="size-4" />}
      {children}
    </button>
  )
}

export function Spinner({ className = 'size-5' }) {
  return (
    <svg className={`animate-spin ${className}`} viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <circle cx="12" cy="12" r="9" stroke="currentColor" strokeWidth="3" opacity="0.25" />
      <path d="M21 12a9 9 0 0 0-9-9" stroke="currentColor" strokeWidth="3" strokeLinecap="round" />
    </svg>
  )
}

export function Loading({ label = 'Loading' }) {
  return (
    <div className="flex items-center justify-center gap-3 py-16 text-muted" role="status">
      <Spinner /> <span>{label}…</span>
    </div>
  )
}

export function ErrorBox({ error, onRetry, className = '' }) {
  if (!error) return null
  const fields = error.fieldErrors ? Object.entries(error.fieldErrors) : []
  return (
    <div role="alert" className={`rounded-xl border-2 border-lacquer/30 bg-[#F8DAD7] p-4 text-sm text-[#8A1812] ${className}`}>
      <p className="font-bold">{error.message}</p>
      {fields.length > 0 && (
        <ul className="mt-1 list-disc pl-5">
          {fields.map(([k, v]) => <li key={k}>{k}: {v}</li>)}
        </ul>
      )}
      {onRetry && <button onClick={onRetry} className="mt-2 font-bold underline">Try again</button>}
    </div>
  )
}

export function Empty({ title, children, action }) {
  return (
    <div className="rounded-2xl border-2 border-dashed border-line bg-white/60 px-6 py-12 text-center">
      <p className="font-display text-xl">{title}</p>
      {children && <p className="mx-auto mt-1 max-w-md text-muted">{children}</p>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  )
}

const badgeTones = {
  green: 'bg-[#DCEFD9] text-[#1E5C3A]',
  red: 'bg-[#F8DAD7] text-[#8A1812]',
  amber: 'bg-gold-soft text-[#6B4A00]',
  grey: 'bg-leaf-soft text-[#44514A]',
  blue: 'bg-[#D9E6F7] text-[#17487F]',
}

export function Badge({ tone = 'grey', children }) {
  return <span className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-bold ${badgeTones[tone]}`}>{children}</span>
}

export const orderTone = (s) =>
  s === 'DELIVERED' ? 'green' : s === 'CANCELLED' ? 'red' : s === 'PENDING' ? 'amber' : 'blue'
export const paymentTone = (s) =>
  s === 'PAID' ? 'green' : s === 'FAILED' || s === 'REFUNDED' ? 'red' : 'amber'
export const verificationTone = (s) =>
  s === 'APPROVED' ? 'green' : s === 'REJECTED' ? 'red' : 'amber'

export const inputCls =
  'w-full rounded-xl border-2 border-line bg-white px-3 py-2.5 text-ink placeholder:text-muted/70 focus:border-flag-blue focus:outline-none disabled:bg-leaf-soft'

export function Field({ label, error, hint, children, className = '' }) {
  return (
    <label className={`block ${className}`}>
      <span className="mb-1 block text-sm font-bold">{label}</span>
      {children}
      {hint && !error && <span className="mt-1 block text-xs text-muted">{hint}</span>}
      {error && <span className="mt-1 block text-xs font-bold text-lacquer">{error}</span>}
    </label>
  )
}

export function Card({ className = '', children }) {
  return <div className={`rounded-2xl border border-line bg-white p-5 ${className}`}>{children}</div>
}

export function PageHeader({ title, children }) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-3">
      <h1 className="text-3xl text-leaf">{title}</h1>
      {children && <div className="flex flex-wrap items-center gap-2">{children}</div>}
    </div>
  )
}

export function Pagination({ page, totalPages, totalElements, onPage }) {
  if (!totalPages || totalPages <= 1) {
    return totalElements ? <p className="mt-4 text-sm text-muted">{totalElements} total</p> : null
  }
  return (
    <nav className="mt-6 flex items-center justify-between gap-3" aria-label="Pagination">
      <p className="text-sm text-muted">Page {page + 1} of {totalPages} · {totalElements} total</p>
      <div className="flex gap-2">
        <Button variant="outline" size="sm" disabled={page <= 0} onClick={() => onPage(page - 1)}>Previous</Button>
        <Button variant="outline" size="sm" disabled={page >= totalPages - 1} onClick={() => onPage(page + 1)}>Next</Button>
      </div>
    </nav>
  )
}

export function Modal({ open, onClose, title, children, wide = false }) {
  const panel = useRef(null)

  useEffect(() => {
    if (!open) return undefined
    const onKey = (e) => e.key === 'Escape' && onClose()
    document.addEventListener('keydown', onKey)
    panel.current?.focus()
    const prev = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', onKey)
      document.body.style.overflow = prev
    }
  }, [open, onClose])

  if (!open) return null
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-ink/60 p-0 sm:items-center sm:p-4" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div
        ref={panel}
        tabIndex={-1}
        role="dialog"
        aria-modal="true"
        aria-label={title}
        className={`max-h-[92vh] w-full overflow-y-auto rounded-t-3xl bg-white p-6 shadow-2xl outline-none sm:rounded-3xl ${wide ? 'sm:max-w-3xl' : 'sm:max-w-lg'}`}
      >
        <div className="mb-4 flex items-start justify-between gap-4">
          <h2 className="text-2xl text-leaf">{title}</h2>
          <button onClick={onClose} aria-label="Close" className="rounded-lg p-1 text-2xl leading-none text-muted hover:bg-leaf-soft">×</button>
        </div>
        {children}
      </div>
    </div>
  )
}

export function ConfirmDialog({ open, title, children, confirmLabel, danger = false, busy, error, onConfirm, onClose }) {
  return (
    <Modal open={open} onClose={onClose} title={title}>
      <div className="space-y-4">
        <div className="text-muted">{children}</div>
        <ErrorBox error={error} />
        <div className="flex justify-end gap-2">
          <Button variant="outline" onClick={onClose}>Keep as is</Button>
          <Button variant={danger ? 'danger' : 'primary'} busy={busy} onClick={onConfirm}>{confirmLabel}</Button>
        </div>
      </div>
    </Modal>
  )
}

export function Table({ head, children }) {
  return (
    <div className="overflow-x-auto rounded-2xl border border-line bg-white">
      <table className="w-full min-w-[40rem] text-left text-sm">
        <thead className="bg-leaf-soft text-ink">
          <tr>{head.map((h) => <th key={h} className="px-4 py-3 font-bold">{h}</th>)}</tr>
        </thead>
        <tbody className="divide-y divide-line">{children}</tbody>
      </table>
    </div>
  )
}
