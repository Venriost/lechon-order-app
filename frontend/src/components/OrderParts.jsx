import { dateTime, money } from '../lib/format'

// All amounts below come straight from the server response. Nothing is recalculated here.
export function OrderItems({ order }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[28rem] text-left text-sm">
        <thead>
          <tr className="border-b border-line text-muted">
            <th className="py-2 pr-3 font-bold">Item</th>
            <th className="py-2 pr-3 text-right font-bold">Qty</th>
            <th className="py-2 pr-3 text-right font-bold">Price each</th>
            <th className="py-2 text-right font-bold">Line total</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-line">
          {order.items.map((i) => (
            <tr key={i.id}>
              <td className="py-2 pr-3">
                <span className="font-semibold">{i.productName}</span>
                {i.variantName && <span className="text-muted"> ({i.variantName})</span>}
              </td>
              <td className="py-2 pr-3 text-right">{i.quantity}</td>
              <td className="py-2 pr-3 text-right">{money(i.unitPrice)}</td>
              <td className="py-2 text-right">{money(i.lineSubtotal)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

export function OrderTotals({ order }) {
  return (
    <dl className="ml-auto w-full max-w-xs space-y-1 text-sm">
      <div className="flex justify-between"><dt>Subtotal</dt><dd>{money(order.subtotal)}</dd></div>
      <div className="flex justify-between"><dt>Delivery fee</dt><dd>{money(order.deliveryFee)}</dd></div>
      <div className="flex justify-between border-t border-line pt-2 text-base font-bold"><dt>Total</dt><dd>{money(order.total)}</dd></div>
    </dl>
  )
}

export function DeliveryInfo({ order }) {
  const d = order.delivery
  if (!d) return null
  return (
    <div className="text-sm">
      {d.label && <p className="font-bold">{d.label}</p>}
      <p>{d.address}</p>
      {d.instructions && <p className="mt-1 text-muted">Note: {d.instructions}</p>}
      {d.latitude != null && (
        <p className="mt-1 text-muted">
          GPS {d.latitude}, {d.longitude}{' · '}
          <a className="font-bold text-lacquer underline" target="_blank" rel="noreferrer"
            href={`https://www.google.com/maps?q=${d.latitude},${d.longitude}`}>Open in Maps</a>
        </p>
      )}
    </div>
  )
}

export function StatusHistory({ order }) {
  if (!order.statusHistory?.length) return null
  return (
    <ul className="space-y-1 text-sm">
      {order.statusHistory.map((h, i) => (
        <li key={i} className="flex justify-between gap-3">
          <span>{h.fromStatus ? `${h.fromStatus} → ${h.toStatus}` : h.toStatus}</span>
          <span className="text-muted">{dateTime(h.changedAt)}</span>
        </li>
      ))}
    </ul>
  )
}
