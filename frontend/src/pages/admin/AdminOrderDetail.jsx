import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../lib/api'
import { useAction, useFetch } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import { NEXT_STATUSES, ORDER_LABEL, PAYMENT_METHOD_LABEL, PAYMENT_STATUS_LABEL, dateTime, deliverySlot } from '../../lib/format'
import StatusTracker from '../../components/StatusTracker'
import { DeliveryInfo, OrderItems, OrderTotals, StatusHistory } from '../../components/OrderParts'
import { Badge, Button, Card, ConfirmDialog, ErrorBox, Loading, PageHeader, orderTone, paymentTone } from '../../components/ui'

export default function AdminOrderDetail() {
  const { id } = useParams()
  const toast = useToast()
  const order = useFetch(() => api.get(`/api/admin/orders/${id}`), [id])
  const payment = useFetch(() => api.get(`/api/payments/${id}`).catch(() => null), [id, order.data?.paymentStatus])
  const move = useAction()
  const markPaid = useAction()
  const [target, setTarget] = useState(null)

  if (order.loading && !order.data) return <Loading label="Loading order" />
  if (order.error) return <ErrorBox error={order.error} onRetry={order.reload} />
  const o = order.data
  if (!o) return null

  const next = NEXT_STATUSES[o.status] || []
  const canMarkPaid = o.paymentMethod === 'CASH_ON_DELIVERY' && o.paymentStatus === 'UNPAID' && o.status !== 'CANCELLED'

  const changeStatus = () => move.run(async () => {
    await api.patch(`/api/admin/orders/${id}/status`, { status: target })
    toast(`Order is now ${ORDER_LABEL[target].toLowerCase()}`)
    setTarget(null)
    order.reload()
  })

  const doMarkPaid = () => markPaid.run(async () => {
    await api.patch(`/api/admin/payments/${id}/mark-paid`)
    toast('Payment marked as paid')
    order.reload()
  })

  return (
    <>
      <p className="mb-2 text-sm"><Link to="/admin/orders" className="font-bold text-lacquer underline">← All orders</Link></p>
      <PageHeader title={`Order ${o.id.slice(0, 8)}`}>
        <Badge tone={orderTone(o.status)}>{ORDER_LABEL[o.status]}</Badge>
        <Badge tone={paymentTone(o.paymentStatus)}>{PAYMENT_STATUS_LABEL[o.paymentStatus]}</Badge>
      </PageHeader>

      <div className="space-y-6">
        <Card className="overflow-x-auto"><StatusTracker status={o.status} /></Card>

        {next.length > 0 && (
          <Card>
            <h2 className="mb-1 text-xl">Update status</h2>
            <p className="mb-3 text-sm text-muted">Only the next valid steps are shown.</p>
            <div className="flex flex-wrap gap-2">
              {next.map((s) => (
                <Button key={s} variant={s === 'CANCELLED' ? 'danger' : 'primary'} onClick={() => { move.clearError(); setTarget(s) }}>
                  {s === 'CANCELLED' ? 'Cancel order' : `Mark as ${ORDER_LABEL[s].toLowerCase()}`}
                </Button>
              ))}
            </div>
          </Card>
        )}

        <div className="grid gap-6 md:grid-cols-2">
          <Card>
            <h2 className="mb-2 text-xl">Customer</h2>
            <p className="font-bold">{o.customerName}</p>
            <p className="text-sm text-muted">{o.customerEmail}</p>
          </Card>
          <Card>
            <h2 className="mb-2 text-xl">Payment</h2>
            <p className="font-bold">{PAYMENT_METHOD_LABEL[o.paymentMethod]}</p>
            <p className="text-sm text-muted">{PAYMENT_STATUS_LABEL[o.paymentStatus]}</p>
            {payment.data?.reference && <p className="mt-1 text-sm text-muted">Reference {payment.data.reference}</p>}
            {canMarkPaid && (
              <div className="mt-3">
                <ErrorBox error={markPaid.error} className="mb-2" />
                <Button variant="gold" size="sm" busy={markPaid.busy} onClick={doMarkPaid}>Mark cash as received</Button>
              </div>
            )}
          </Card>
        </div>

        <Card>
          <h2 className="mb-2 text-xl">Delivery</h2>
          <p className="mb-3 font-bold">{deliverySlot(o.deliveryDate, o.deliveryTime)}</p>
          <DeliveryInfo order={o} />
        </Card>

        <Card>
          <h2 className="mb-3 text-xl">Items</h2>
          <OrderItems order={o} />
          <div className="mt-4"><OrderTotals order={o} /></div>
        </Card>

        <Card>
          <h2 className="mb-3 text-xl">History</h2>
          <StatusHistory order={o} />
          <p className="mt-3 text-xs text-muted">Placed {dateTime(o.createdAt)}</p>
        </Card>
      </div>

      <ConfirmDialog
        open={!!target}
        title={target === 'CANCELLED' ? 'Cancel this order?' : 'Change the order status?'}
        confirmLabel={target === 'CANCELLED' ? 'Cancel order' : 'Update status'}
        danger={target === 'CANCELLED'}
        busy={move.busy}
        error={move.error}
        onConfirm={changeStatus}
        onClose={() => setTarget(null)}
      >
        {target === 'CANCELLED'
          ? 'The order will be cancelled and cannot be restored.'
          : `The order will move from ${ORDER_LABEL[o.status].toLowerCase()} to ${target ? ORDER_LABEL[target].toLowerCase() : ''}.`}
      </ConfirmDialog>
    </>
  )
}
