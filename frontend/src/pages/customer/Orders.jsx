import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../lib/api'
import { useFetch } from '../../lib/hooks'
import { ORDER_LABEL, PAYMENT_STATUS_LABEL, deliverySlot, money } from '../../lib/format'
import { Badge, Empty, ErrorBox, Loading, PageHeader, Pagination, orderTone, paymentTone } from '../../components/ui'

export default function Orders() {
  const [page, setPage] = useState(0)
  const { data, loading, error, reload } = useFetch(
    () => api.get('/api/orders', { page, size: 10, sort: 'createdAt', direction: 'desc' }),
    [page],
  )

  return (
    <>
      <PageHeader title="My orders" />
      {loading && !data && <Loading label="Loading your orders" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && data.content.length === 0 && (
        <Empty title="No orders yet" action={<Link to="/" className="inline-block rounded-xl bg-lacquer px-5 py-2.5 font-bold text-white">Browse the menu</Link>}>
          Your orders will show up here once you place one.
        </Empty>
      )}
      {data && data.content.length > 0 && (
        <ul className={`space-y-3 ${loading ? 'opacity-60' : ''}`}>
          {data.content.map((o) => (
            <li key={o.id}>
              <Link to={`/orders/${o.id}`} className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-line bg-white p-4 transition-shadow hover:shadow-lg">
                <div>
                  <p className="font-bold">Delivery on {deliverySlot(o.deliveryDate, o.deliveryTime)}</p>
                  <p className="text-sm text-muted">
                    {(() => { const n = o.items.reduce((sum, i) => sum + i.quantity, 0); return `${n} ${n === 1 ? 'item' : 'items'}` })()} · order {o.id.slice(0, 8)}
                  </p>
                </div>
                <div className="flex items-center gap-3">
                  <Badge tone={orderTone(o.status)}>{ORDER_LABEL[o.status]}</Badge>
                  <Badge tone={paymentTone(o.paymentStatus)}>{PAYMENT_STATUS_LABEL[o.paymentStatus]}</Badge>
                  <span className="font-display text-xl text-lacquer">{money(o.total)}</span>
                </div>
              </Link>
            </li>
          ))}
        </ul>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
    </>
  )
}
