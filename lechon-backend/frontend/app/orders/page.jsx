'use client';
import Link from 'next/link';
import Protected from '@/components/Protected';
import { api } from '@/lib/api';
import { STATUS_LABEL, fmtTime, peso } from '@/lib/format';
import { useLoad } from '@/lib/useAsync';

export default function Orders() {
  return <Protected roles={['customer']}>{() => <List />}</Protected>;
}

function List() {
  const { data, error } = useLoad(() => api('/orders'));
  return (
    <>
      <div className="row" style={{ justifyContent: 'space-between' }}><h1>My orders</h1><Link className="btn" href="/order">New order</Link></div>
      {error && <p className="error">{error}</p>}
      {data && data.length === 0 && <p className="muted">No orders yet. Place your first order to get a quote.</p>}
      {(data || []).map((o) => (
        <Link key={o.id} href={`/orders/${o.id}`} style={{ textDecoration: 'none', color: 'inherit' }}>
          <article className="card">
            <div className="row" style={{ justifyContent: 'space-between' }}>
              <strong>Delivery {o.delivery_date} {fmtTime(o.delivery_time)}</strong>
              <span className={`pill ${o.status === 'declined' || o.status === 'expired' ? 'bad' : ''}`}>{STATUS_LABEL[o.status]}</span>
            </div>
            <p className="muted">Quote: {o.quote_total ? peso(o.quote_total) : 'waiting for staff'}{o.payment_status ? ` · Payment: ${o.payment_status}` : ''}</p>
          </article>
        </Link>
      ))}
    </>
  );
}
