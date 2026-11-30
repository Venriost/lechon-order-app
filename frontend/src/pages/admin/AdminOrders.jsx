import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../lib/api'
import { useFetch } from '../../lib/hooks'
import { ORDER_FLOW, ORDER_LABEL, PAYMENT_STATUS_LABEL, deliverySlot, money } from '../../lib/format'
import { Badge, Empty, ErrorBox, Loading, PageHeader, Pagination, Table, orderTone, paymentTone } from '../../components/ui'

const SORTS = {
  'createdAt:desc': { label: 'Newest first', sort: 'createdAt', direction: 'desc' },
  'deliveryDate:asc': { label: 'Delivery date, soonest', sort: 'deliveryDate', direction: 'asc' },
  'total:desc': { label: 'Total, highest', sort: 'total', direction: 'desc' },
  'status:asc': { label: 'Status', sort: 'status', direction: 'asc' },
}

export default function AdminOrders() {
  const [status, setStatus] = useState('')
  const [sortKey, setSortKey] = useState('createdAt:desc')
  const [page, setPage] = useState(0)
  const { sort, direction } = SORTS[sortKey]
  const { data, loading, error, reload } = useFetch(
    () => api.get('/api/admin/orders', { status, page, size: 15, sort, direction }),
    [status, sortKey, page],
  )

  return (
    <>
      <PageHeader title="Orders">
        <select aria-label="Filter by status" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }} className="rounded-xl border-2 border-line bg-white px-3 py-2 text-sm">
          <option value="">All statuses</option>
          {[...ORDER_FLOW, 'CANCELLED'].map((s) => <option key={s} value={s}>{ORDER_LABEL[s]}</option>)}
        </select>
        <select aria-label="Sort orders" value={sortKey} onChange={(e) => { setSortKey(e.target.value); setPage(0) }} className="rounded-xl border-2 border-line bg-white px-3 py-2 text-sm">
          {Object.entries(SORTS).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
        </select>
      </PageHeader>

      {loading && !data && <Loading label="Loading orders" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && data.content.length === 0 && <Empty title="No orders found">{status ? 'No orders have this status.' : 'Orders will appear here when customers place them.'}</Empty>}
      {data && data.content.length > 0 && (
        <div className={loading ? 'opacity-60' : ''}>
          <Table head={['Order', 'Customer', 'Delivery', 'Status', 'Payment', 'Total']}>
            {data.content.map((o) => (
              <tr key={o.id} className="hover:bg-leaf-soft/50">
                <td className="px-4 py-3"><Link to={`/admin/orders/${o.id}`} className="font-bold text-lacquer underline">{o.id.slice(0, 8)}</Link></td>
                <td className="px-4 py-3"><span className="block font-semibold">{o.customerName}</span><span className="text-muted">{o.customerEmail}</span></td>
                <td className="px-4 py-3">{deliverySlot(o.deliveryDate, o.deliveryTime)}</td>
                <td className="px-4 py-3"><Badge tone={orderTone(o.status)}>{ORDER_LABEL[o.status]}</Badge></td>
                <td className="px-4 py-3"><Badge tone={paymentTone(o.paymentStatus)}>{PAYMENT_STATUS_LABEL[o.paymentStatus]}</Badge></td>
                <td className="px-4 py-3 font-bold">{money(o.total)}</td>
              </tr>
            ))}
          </Table>
        </div>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
    </>
  )
}
