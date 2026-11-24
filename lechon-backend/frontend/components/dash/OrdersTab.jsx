'use client';
import { useState } from 'react';
import { api } from '@/lib/api';
import { STATUS_LABEL, TIME_MAX, TIME_MIN, fmtDate, fmtTime, minDeliveryDate, peso } from '@/lib/format';
import { useAction, useLoad } from '@/lib/useAsync';

export default function OrdersTab() {
  const [status, setStatus] = useState('');
  const [openId, setOpenId] = useState(null);
  const { data, error, reload } = useLoad(() => api('/admin/orders' + (status ? `?status=${status}` : '')), [status]);
  return (
    <>
      <label>Filter by status
        <select value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All</option>
          {Object.entries(STATUS_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
      </label>
      {error && <p className="error">{error}</p>}
      <div className="scroll"><table>
        <thead><tr><th>Customer</th><th>Delivery</th><th>Status</th><th>Quote</th><th></th></tr></thead>
        <tbody>
          {(data || []).map((o) => (
            <tr key={o.id}>
              <td>{o.customer_name}</td><td>{o.delivery_date} {fmtTime(o.delivery_time)}</td>
              <td><span className="pill">{STATUS_LABEL[o.status]}</span></td><td>{o.quote_total ? peso(o.quote_total) : '-'}</td>
              <td><button className="alt" onClick={() => setOpenId(openId === o.id ? null : o.id)}>{openId === o.id ? 'Close' : 'Open'}</button></td>
            </tr>
          ))}
        </tbody>
      </table></div>
      {data && data.length === 0 && <p className="muted">No orders match this filter.</p>}
      {openId && <OrderPanel key={openId} id={openId} onChange={reload} />}
    </>
  );
}

function OrderPanel({ id, onChange }) {
  const { data, error, reload } = useLoad(() => api(`/orders/${id}`), [id]);
  if (error) return <p className="error">{error}</p>;
  if (!data) return <p className="muted">Loading…</p>;
  const refresh = async () => { await reload(); await onChange(); };
  const { order, items, delivery, quote, payments } = data;
  return (
    <section className="card" aria-label="Order detail">
      <h2>{order.customer_name} <span className="pill">{STATUS_LABEL[order.status]}</span></h2>
      <p>Phone {order.customer_phone || '-'} · Guests {order.guest_count ?? '-'}{order.notes ? ` · ${order.notes}` : ''}</p>
      {order.received_confirmed_at && <p className="okmsg">Customer confirmed receipt {fmtDate(order.received_confirmed_at)}.</p>}
      <table><tbody>{items.map((i) => <tr key={i.id}><td>{i.product_name}</td><td>×{i.quantity}</td><td>{i.unit_price_snapshot != null ? peso(i.unit_price_snapshot) : 'unpriced'}</td></tr>)}</tbody></table>
      {['pending_review', 'expired', 'quoted'].includes(order.status) && <QuoteForm orderId={id} items={items} revise={order.status === 'quoted'} quote={quote} onDone={refresh} />}
      <DeliveryForm orderId={id} delivery={delivery} status={order.status} onDone={refresh} />
      <Payments payments={payments} onDone={refresh} />
    </section>
  );
}

function QuoteForm({ orderId, items, revise, quote, onDone }) {
  const [prices, setPrices] = useState({});
  const [expires, setExpires] = useState(() => new Date(Date.now() + 3 * 86400000 - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16));
  const { busy, error, run } = useAction();
  const submit = (e) => {
    e.preventDefault();
    return run(async () => {
      await api(`/admin/orders/${orderId}/quote`, { method: 'POST', body: {
        items: items.map((i) => ({ orderItemId: i.id, unitPrice: Number(prices[i.id]) })), expiresAt: new Date(expires).toISOString() } });
      await onDone();
    });
  };
  return (
    <form onSubmit={submit} className="card">
      <h3>{revise ? 'Revise quote' : 'Send quote'}</h3>
      {revise && quote && <p className="muted">Current quote {peso(quote.total_price)} expires {fmtDate(quote.expires_at)}.</p>}
      {items.map((i) => (
        <label key={i.id}>{i.product_name} ×{i.quantity}: price each (₱)
          <input type="number" min="0" step="0.01" required inputMode="decimal" value={prices[i.id] ?? ''} onChange={(e) => setPrices({ ...prices, [i.id]: e.target.value })} />
        </label>
      ))}
      <label>Quote expires<input type="datetime-local" required value={expires} onChange={(e) => setExpires(e.target.value)} /></label>
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={busy}>{revise ? 'Save revised quote' : 'Send quote'}</button>
    </form>
  );
}

function DeliveryForm({ orderId, delivery, status, onDone }) {
  const [v, setV] = useState({ deliveryFee: delivery.delivery_fee ?? '', driverName: delivery.driver_name ?? '', recipientName: delivery.recipient_name, recipientPhone: delivery.recipient_phone, address: delivery.address, landmark: delivery.landmark ?? '', instructions: delivery.instructions ?? '', deliveryDate: delivery.delivery_date, deliveryTime: (delivery.delivery_time || '').slice(0, 5) });
  const { busy, error, notice, run } = useAction();
  const set = (k) => (e) => setV({ ...v, [k]: e.target.value });
  const patch = (extra = {}, msg = 'Saved.') => run(async () => {
    await api(`/admin/orders/${orderId}/delivery`, { method: 'PATCH', body: {
      deliveryFee: v.deliveryFee === '' ? null : Number(v.deliveryFee), driverName: v.driverName || null, recipientName: v.recipientName, recipientPhone: v.recipientPhone,
      address: v.address, landmark: v.landmark || null, instructions: v.instructions || null,
      deliveryDate: v.deliveryDate !== delivery.delivery_date ? v.deliveryDate : null, deliveryTime: v.deliveryTime ? v.deliveryTime + ':00' : null, ...extra } });
    await onDone();
  }, msg);
  return (
    <div className="card">
      <h3>Delivery</h3>
      <div className="grid2">
        <label>Delivery fee (₱)<input type="number" min="0" step="0.01" value={v.deliveryFee} onChange={set('deliveryFee')} /></label>
        <label>Driver<input value={v.driverName} onChange={set('driverName')} /></label>
        <label>Date<input type="date" min={v.deliveryDate !== delivery.delivery_date ? minDeliveryDate() : undefined} value={v.deliveryDate} onChange={set('deliveryDate')} /></label>
        <label>Time<input type="time" min={TIME_MIN} max={TIME_MAX} value={v.deliveryTime} onChange={set('deliveryTime')} /></label>
        <label>Recipient<input value={v.recipientName} onChange={set('recipientName')} /></label>
        <label>Phone<input value={v.recipientPhone} onChange={set('recipientPhone')} /></label>
      </div>
      <label>Address<input value={v.address} onChange={set('address')} /></label>
      <label>Landmark<input value={v.landmark} onChange={set('landmark')} /></label>
      <label>Instructions<textarea value={v.instructions} onChange={set('instructions')} /></label>
      <div className="row">
        <button disabled={busy} onClick={() => patch()}>Save delivery details</button>
        {status === 'paid' && <button disabled={busy} className="alt" onClick={() => patch({ status: 'out_for_delivery' }, 'Marked out for delivery.')}>Mark out for delivery</button>}
        {status === 'out_for_delivery' && <>
          <button disabled={busy} className="alt" onClick={() => run(async () => { await api(`/admin/orders/${orderId}/tracking/advance`, { method: 'POST' }); await onDone(); }, 'Simulated tracking advanced 25%.')}>Advance simulated tracking</button>
          <button disabled={busy} onClick={() => patch({ status: 'delivered' }, 'Marked delivered.')}>Mark delivered</button>
        </>}
      </div>
      {error && <p className="error" role="alert">{error}</p>}{notice && <p className="okmsg">{notice}</p>}
    </div>
  );
}

function Payments({ payments, onDone }) {
  const { busy, error, run } = useAction();
  if (!payments.length) return <p className="muted">No payments yet.</p>;
  return (
    <div className="card">
      <h3>Payments (simulated)</h3>
      <table><tbody>{payments.map((p) => (
        <tr key={p.id}><td>{peso(p.amount)}</td><td>{p.method.replace('_', ' ')}</td><td><span className={`pill ${p.status === 'failed' ? 'bad' : ''}`}>{p.status}</span></td>
          <td>{p.status === 'pending' && p.method !== 'simulated_card' && <button disabled={busy} className="alt" onClick={() => run(async () => { await api(`/admin/payments/${p.id}/mark-paid`, { method: 'POST' }); await onDone(); })}>Mark paid</button>}</td></tr>
      ))}</tbody></table>
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  );
}
