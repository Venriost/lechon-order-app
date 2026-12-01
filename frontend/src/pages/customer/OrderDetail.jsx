import { useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { api } from '../../lib/api'
import { useAction, useFetch } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import { ORDER_LABEL, PAYMENT_METHOD_LABEL, PAYMENT_STATUS_LABEL, deliverySlot, dateTime } from '../../lib/format'
import StatusTracker from '../../components/StatusTracker'
import { DeliveryInfo, OrderItems, OrderTotals, StatusHistory } from '../../components/OrderParts'
import { Badge, Button, Card, ConfirmDialog, ErrorBox, Loading, PageHeader, orderTone, paymentTone } from '../../components/ui'

export default function OrderDetail() {
  const { id } = useParams()
  const placed = useLocation().state?.placed
  const toast = useToast()
  const order = useFetch(() => api.get(`/api/orders/${id}`), [id])
  const payment = useFetch(() => api.get(`/api/payments/${id}`).catch(() => null), [id, order.data?.paymentStatus])
  const cancel = useAction()
  const pay = useAction()
  const [confirming, setConfirming] = useState(false)

  if (order.loading && !order.data) return <Loading label="Loading your order" />
  if (order.error) return <ErrorBox error={order.error} onRetry={order.reload} />
  const o = order.data
  if (!o) return null

  const canCancel = o.status === 'PENDING' || o.status === 'CONFIRMED'
  const needsPayment = o.paymentMethod === 'MOCK_ONLINE_PAYMENT' && o.paymentStatus !== 'PAID' && o.status !== 'CANCELLED'

  const doCancel = () => cancel.run(async () => {
    await api.patch(`/api/orders/${id}/cancel`)
    setConfirming(false)
    toast('Order cancelled')
    order.reload()
  })

  const simulate = (outcome) => pay.run(async () => {
    await api.post('/api/payments/mock', { orderId: id, outcome })
    toast(outcome === 'SUCCESS' ? 'Payment recorded as paid' : 'Payment recorded as failed', outcome === 'SUCCESS' ? 'ok' : 'error')
    order.reload()
  })

  return (
    <>
      <p className="mb-2 text-sm"><Link to="/orders" className="font-bold text-lacquer underline">← All orders</Link></p>
      <PageHeader title={`Order ${o.id.slice(0, 8)}`}>
        <Badge tone={orderTone(o.status)}>{ORDER_LABEL[o.status]}</Badge>
        <Badge tone={paymentTone(o.paymentStatus)}>{PAYMENT_STATUS_LABEL[o.paymentStatus]}</Badge>
      </PageHeader>

      {placed && <p role="status" className="mb-6 rounded-2xl bg-[#DCEFD9] px-5 py-4 font-bold text-[#1E5C3A]">Order placed. We will confirm it soon.</p>}

      <div className="space-y-6">
        <Card className="overflow-x-auto"><StatusTracker status={o.status} /></Card>

        {needsPayment && (
          <Card className="border-gold bg-gold-soft/50">
            <h2 className="text-xl">Pay for this order</h2>
            <p className="mb-3 text-sm text-muted">This is a simulated payment. Pick the result you want to record. No real money moves.</p>
            <ErrorBox error={pay.error} className="mb-3" />
            <div className="flex flex-wrap gap-2">
              <Button variant="gold" busy={pay.busy} onClick={() => simulate('SUCCESS')}>Pay now</Button>
              <Button variant="outline" disabled={pay.busy} onClick={() => simulate('FAILURE')}>Simulate a failed payment</Button>
            </div>
          </Card>
        )}

        <div className="grid gap-6 md:grid-cols-2">
          <Card>
            <h2 className="mb-2 text-xl">Delivery</h2>
            <p className="mb-3 font-bold">{deliverySlot(o.deliveryDate, o.deliveryTime)}</p>
            <DeliveryInfo order={o} />
          </Card>
          <Card>
            <h2 className="mb-2 text-xl">Payment</h2>
            <p className="font-bold">{PAYMENT_METHOD_LABEL[o.paymentMethod]}</p>
            <p className="text-sm text-muted">{PAYMENT_STATUS_LABEL[o.paymentStatus]}</p>
            {payment.data?.reference && <p className="mt-2 text-sm text-muted">Reference {payment.data.reference}</p>}
            {payment.data?.note && <p className="text-sm text-muted">{payment.data.note}</p>}
          </Card>
        </div>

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

        {canCancel && (
          <Card>
            <h2 className="mb-1 text-xl">Cancel this order</h2>
            <p className="mb-3 text-sm text-muted">You can cancel until 24 hours before delivery. If you already paid, the payment is marked as refunded.</p>
            <Button variant="danger" onClick={() => { cancel.clearError(); setConfirming(true) }}>Cancel order</Button>
          </Card>
        )}
      </div>

      <ConfirmDialog
        open={confirming}
        title="Cancel this order?"
        confirmLabel="Cancel order"
        danger
        busy={cancel.busy}
        error={cancel.error}
        onConfirm={doCancel}
        onClose={() => setConfirming(false)}
      >
        The order will be cancelled and cannot be restored. You would need to place a new one.
      </ConfirmDialog>
    </>
  )
}
