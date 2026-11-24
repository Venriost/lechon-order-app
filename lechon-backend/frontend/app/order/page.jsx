'use client';
import { useRouter } from 'next/navigation';
import { useState } from 'react';
import Protected from '@/components/Protected';
import { api } from '@/lib/api';
import { TIME_MAX, TIME_MIN, minDeliveryDate } from '@/lib/format';
import { useAction, useLoad } from '@/lib/useAsync';

export default function OrderPage() {
  return <Protected roles={['customer']}>{() => <OrderForm />}</Protected>;
}

function OrderForm() {
  const router = useRouter();
  const { data: products } = useLoad(() => api('/products'));
  const [qty, setQty] = useState({});
  const [d, setD] = useState({ guestCount: '', notes: '', date: '', time: '', recipientName: '', recipientPhone: '', address: '', landmark: '', instructions: '' });
  const [clientError, setClientError] = useState(null);
  const { busy, error, run } = useAction();
  const set = (k) => (e) => setD({ ...d, [k]: e.target.value });
  const min = minDeliveryDate();

  async function submit(e) {
    e.preventDefault(); setClientError(null);
    const items = Object.entries(qty).filter(([, q]) => Number(q) > 0).map(([productId, q]) => ({ productId, quantity: Number(q) }));
    if (!items.length) return setClientError('Add at least one item.');
    if (d.date < min) return setClientError('Delivery needs at least 2 days’ notice.');
    if (d.time < TIME_MIN || d.time > TIME_MAX) return setClientError('Delivery time must be between 5:00 AM and 9:00 PM.');
    const res = await run(() => api('/orders', { method: 'POST', body: {
      guestCount: d.guestCount ? Number(d.guestCount) : null, notes: d.notes || null, items,
      delivery: { date: d.date, time: d.time.length === 5 ? d.time + ':00' : d.time, recipientName: d.recipientName, recipientPhone: d.recipientPhone, address: d.address, landmark: d.landmark || null, instructions: d.instructions || null },
    } }));
    if (res) router.push(`/orders/${res.id}`);
  }

  return (
    <form onSubmit={submit}>
      <h1>Place an order</h1>
      <p className="muted">You won&rsquo;t be charged now. Staff review your order and send a price. You can accept or decline it. Submitted orders can&rsquo;t be edited.</p>
      <section className="card">
        <h2>What do you need?</h2>
        {!products && <p className="muted">Loading menu…</p>}
        <ul className="menu">
          {(products || []).map((p) => (
            <li key={p.id}>
              <span className="name">{p.name}</span>
              <span>{p.description}</span>
              {p.components.length > 0 && <span className="muted">Includes: {p.components.map((c) => c.name).join(', ')}</span>}
              <span className="tag">Price will be quoted after review</span>
              <label className="inline">Quantity <input type="number" min="0" max="99" inputMode="numeric" style={{ width: '5rem' }} value={qty[p.id] ?? ''} onChange={(e) => setQty({ ...qty, [p.id]: e.target.value })} /></label>
            </li>
          ))}
        </ul>
        <label>Guest count (optional)<input type="number" min="1" inputMode="numeric" value={d.guestCount} onChange={set('guestCount')} /></label>
        <label>Notes (optional)<textarea value={d.notes} onChange={set('notes')} /></label>
      </section>
      <section className="card">
        <h2>Delivery</h2>
        <div className="grid2">
          <label>Date (at least 2 days from today)<input type="date" required min={min} value={d.date} onChange={set('date')} /></label>
          <label>Time (5:00 AM to 9:00 PM)<input type="time" required min={TIME_MIN} max={TIME_MAX} value={d.time} onChange={set('time')} /></label>
          <label>Recipient name<input required value={d.recipientName} onChange={set('recipientName')} /></label>
          <label>Recipient phone<input required type="tel" value={d.recipientPhone} onChange={set('recipientPhone')} /></label>
        </div>
        <label>Delivery address<input required value={d.address} onChange={set('address')} /></label>
        <label>Landmark (optional)<input value={d.landmark} onChange={set('landmark')} /></label>
        <label>Instructions (optional)<textarea value={d.instructions} onChange={set('instructions')} /></label>
      </section>
      {(clientError || error) && <p className="error" role="alert">{clientError || error}</p>}
      <button disabled={busy}>{busy ? 'Sending…' : 'Send order for a quote'}</button>
    </form>
  );
}
