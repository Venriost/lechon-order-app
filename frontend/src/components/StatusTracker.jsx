import { ORDER_FLOW, ORDER_LABEL } from '../lib/format'

const FLAG = ['#C62828', '#F2B01E', '#2E7D4F', '#1E5AA8', '#E4568A', '#C62828']

// Order progress shown as pennants on a string. Reached steps are coloured.
export default function StatusTracker({ status }) {
  if (status === 'CANCELLED') {
    return (
      <div className="rounded-xl bg-[#F8DAD7] px-4 py-3 text-sm font-bold text-[#8A1812]" role="status">
        This order was cancelled.
      </div>
    )
  }
  const current = ORDER_FLOW.indexOf(status)
  return (
    <ol className="relative flex min-w-[34rem] justify-between" aria-label="Order progress">
      <div className="absolute left-0 right-0 top-1 h-0.5 bg-leaf" aria-hidden="true" />
      {ORDER_FLOW.map((s, i) => {
        const reached = i <= current
        return (
          <li key={s} className="relative flex w-1/6 flex-col items-center gap-2 text-center" aria-current={i === current ? 'step' : undefined}>
            <span
              className={reached ? 'pennant' : ''}
              style={{
                width: 34, height: 40,
                clipPath: 'polygon(0 0, 100% 0, 50% 100%)',
                background: reached ? FLAG[i] : '#D5DCC6',
              }}
              aria-hidden="true"
            />
            <span className={`text-xs leading-tight ${i === current ? 'font-bold text-ink' : reached ? 'text-ink' : 'text-muted'}`}>
              {ORDER_LABEL[s]}
              {i === current && <span className="sr-only"> (current)</span>}
            </span>
          </li>
        )
      })}
    </ol>
  )
}
