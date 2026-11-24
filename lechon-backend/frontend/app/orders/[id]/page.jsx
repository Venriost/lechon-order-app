'use client';
import Link from 'next/link';
import { useParams } from 'next/navigation';
import { useState } from 'react';
import Protected from '@/components/Protected';
import StatusTrack from '@/components/StatusTrack';
import Tracking from '@/components/Tracking';
import { api } from '@/lib/api';
import { fmtDate, fmtTime, peso } from '@/lib/format';
import { useAction, useLoad } from '@/lib/useAsync';

export default function OrderDetailPage() {
  return <Protected roles={['customer']}>{() => <Detail />}</Protected>;
}

function Detail() {
  const { id } = useParams();
  const { data, error, reload } = useLoad(() => api(`/orders/${id}`), [id]);
  const { busy, error: actionError, run } = useAction();
  const [tick, setTick] = useState(0);
  if (error) return <p className="error">{error}</p>;
  if (!data) return <p className="muted">Loading…</p>;
  const { order, items, delivery, quote, payments } = data;
  const act = (path, msg) => run(async () => { await api(path, { method: 'POST' }); await reload(); setTick((t) => t + 1); }, msg);
  const lastPay = payments[0];

  return (
    <>
      <p><Link href="/orders">← My orders</Link></p>
      <h1>Order status</h1>
      <StatusTrack status={order.status} />

      {order.status === 'quoted' && quote?.status === 'active' && (
        <section className="card" aria-label="Quote">
          <h2>Your quote: {peso(quote.total_price)}</h2>
          <p>Valid until <strong>{fmtDate(quote.expires_at)}</strong>. After that the quote expires and staff would need to send a new one.</p>
          <div className="row">
            <button disabled={busy} onClick={() => act(`/orders/${id}/quote/accept`)}>Accept quote</button>
            <button className="alt" disabled={busy} onClick={() => act(`/orders/${id}/quote/decline`)}>Decline</button>
          </div>
        </section>
      )}
      {order.status === 'expired' && <p className="error">This quote expired. Contact the shop for a new quote.</p>}
      {order.status === 'accepted' && (
        <section className="card">
          <h2>Ready to pay</h2>
          <p>Total {peso(Number(quote.total_price) + Number(delivery.delivery_fee || 0))}{delivery.delivery_fee == null ? ' (delivery fee not set yet)' : ''}.</p>
          <Link className="btn" href={`/pay/${id}`}>Go to simulated checkout</Link>
        </section>
      )}
      {order.status === 'delivered' && (
        <section className="card">
          <h2>Did your order arrive?</h2>
          <button disabled={busy} onClick={() => act(`/orders/${id}/confirm-receipt`)}>Confirm I received it</button>
        </section>
      )}
      {order.received_confirmed_at && <p className="okmsg">Receipt confirmed {fmtDate(order.received_confirmed_at)}.</p>}
      {actionError && <p className="error" role="alert">{actionError}</p>}

      {['out_for_delivery', 'delivered', 'completed'].includes(order.status) && <Tracking orderId={id} refreshKey={tick} />}

      <section className="card">
        <h3>Items</h3>
        <table><tbody>
          {items.map((i) => <tr key={i.id}><td>{i.product_name}</td><td>×{i.quantity}</td><td>{i.unit_price_snapshot != null ? peso(i.unit_price_snapshot) + ' each' : 'Price will be quoted after review'}</td></tr>)}
        </tbody></table>
      </section>
      <section className="card">
        <h3>Delivery</h3>
        <p>{delivery.delivery_date} at {fmtTime(delivery.delivery_time)}<br />{delivery.recipient_name} · {delivery.recipient_phone}<br />{delivery.address}{delivery.landmark ? ` (${delivery.landmark})` : ''}</p>
        {delivery.instructions && <p className="muted">{delivery.instructions}</p>}
        <p>Delivery fee: {delivery.delivery_fee != null ? peso(delivery.delivery_fee) : 'set by staff'} · Driver: {delivery.driver_name || 'not assigned yet'}</p>
        <p className="muted">Submitted orders can&rsquo;t be edited. Contact the shop to correct a detail.</p>
      </section>
      <section className="card">
        <h3>Payment</h3>
        {lastPay ? <p>{peso(lastPay.amount)} via {lastPay.method.replace('_', ' ')}: <span className={`pill ${lastPay.status === 'failed' ? 'bad' : ''}`}>{lastPay.status}</span> (simulated)</p> : <p className="muted">No payment yet.</p>}
      </section>
    </>
  );
}
