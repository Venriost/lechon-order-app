'use client';
import Link from 'next/link';
import { Header, SimNote } from '@/components/Protected';
import { useLoad } from '@/lib/useAsync';
import { api } from '@/lib/api';

export default function Home() {
  const { data, error } = useLoad(() => api('/products'));
  return (
    <>
      <Header />
      <main>
        <section className="hero">
          <h1>Whole roasted. Priced after you ask.</h1>
          <p>Tell us what you need and when. We review your order, send you a price, and you decide. Deliveries need at least 2 days&rsquo; notice, between 5:00 AM and 9:00 PM.</p>
          <div className="row"><Link className="btn" href="/register">Create an account</Link><Link className="btn alt" href="/login">Log in</Link></div>
        </section>
        <section className="card" aria-label="Menu">
          <h2>Menu</h2>
          {error && <p className="error">{error}</p>}
          {!data && !error && <p className="muted">Loading menu…</p>}
          <ul className="menu">
            {(data || []).map((p) => (
              <li key={p.id}>
                <span className="name">{p.name}</span>
                <span>{p.description}</span>
                {p.components.length > 0 && <span className="muted">Includes: {p.components.map((c) => `${c.name}${c.quantity > 1 ? ` ×${c.quantity}` : ''}`).join(', ')}</span>}
                <span className="tag">Price will be quoted after review</span>
              </li>
            ))}
          </ul>
        </section>
        <SimNote />
      </main>
    </>
  );
}
