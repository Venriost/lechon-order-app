'use client';
import Link from 'next/link';
import { useParams } from 'next/navigation';
import { useState } from 'react';
import Protected, { SimNote } from '@/components/Protected';
import { api } from '@/lib/api';
import { peso } from '@/lib/format';
import { useAction, useLoad } from '@/lib/useAsync';

export default function PayPage() {
  return <Protected roles={['customer']}>{() => <Checkout />}</Protected>;
}

function Checkout() {
  const { orderId } = useParams();
  const { data, error, reload } = useLoad(() => api(`/orders/${orderId}`), [orderId]);
  const { busy, error: actionError, run } = useAction();
  const [method, setMethod] = useState('simulated_card');
  if (error) return <p className="error">{error}</p>;
  if (!data) return <p className="muted">Loading…</p>;
  const { order, payments } = data;
  const pending = payments.find((p) => p.status === 'pending');
  const failed = !pending && payments[0]?.status === 'failed';

  return (
    <>
      <p><Link href={`/orders/${orderId}`}>← Back to order</Link></p>
      <h1>Simulated checkout</h1>
      <SimNote>This is a pretend payment page. Nothing is charged and no card details are collected.</SimNote>
      {order.status === 'paid' || ['out_for_delivery', 'delivered', 'completed'].includes(order.status) ? (
        <p className="okmsg">Payment recorded (simulated). <Link href={`/orders/${orderId}`}>View order</Link></p>
      ) : order.status !== 'accepted' ? (
        <p className="error">Payment opens after you accept a quote.</p>
      ) : !pending ? (
        <section className="card">
          {failed && <p className="error" role="alert">The simulated payment failed ({payments[0].failure_reason}). You can try again.</p>}
          <fieldset style={{ border: 0, padding: 0 }}>
            <legend><strong>Payment method</strong></legend>
            {[['simulated_card', 'Simulated card (instant)'], ['cash', 'Cash (staff confirm)'], ['bank_transfer', 'Bank transfer (staff confirm)']].map(([v, l]) => (
              <label key={v} className="inline"><input type="radio" name="m" checked={method === v} onChange={() => setMethod(v)} /> {l}</label>
            ))}
          </fieldset>
          <button disabled={busy} onClick={() => run(async () => { await api(`/orders/${orderId}/payments`, { method: 'POST', body: { method } }); await reload(); })}>{failed ? 'Retry payment' : 'Continue'}</button>
        </section>
      ) : (
        <section className="card">
          <h2>{peso(pending.amount)}</h2>
          {pending.method === 'simulated_card' ? (
            <>
              <p>Choose what the simulation should do.</p>
              <div className="row">
                <button disabled={busy} onClick={() => run(async () => { await api(`/payments/${pending.id}/simulate`, { method: 'POST', body: { outcome: 'success' } }); await reload(); })}>Simulate successful payment</button>
                <button className="alt" disabled={busy} onClick={() => run(async () => { await api(`/payments/${pending.id}/simulate`, { method: 'POST', body: { outcome: 'fail' } }); await reload(); })}>Simulate failed payment</button>
              </div>
            </>
          ) : <p>Waiting for staff to confirm your {pending.method.replace('_', ' ')} payment (simulated).</p>}
        </section>
      )}
      {actionError && <p className="error" role="alert">{actionError}</p>}
    </>
  );
}
