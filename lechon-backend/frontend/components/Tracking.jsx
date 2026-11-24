'use client';
import { useLoad } from '@/lib/useAsync';
import { api } from '@/lib/api';

/** Draws the SIMULATED route. No map tiles, no device location, no live rider feed. */
export default function Tracking({ orderId, refreshKey }) {
  const { data, error } = useLoad(() => api(`/orders/${orderId}/tracking`), [orderId, refreshKey]);
  if (error) return <p className="error">{error}</p>;
  if (!data) return null;
  const pts = data.waypoints;
  const path = pts.map((p) => `${p.x},${p.y}`).join(' ');
  // position of the marker along the polyline by progress %
  const seg = pts.length - 1;
  const t = (Number(data.progress) / 100) * seg;
  const i = Math.min(Math.floor(t), seg - 1);
  const f = t - i;
  const mx = pts[i].x + (pts[i + 1].x - pts[i].x) * f;
  const my = pts[i].y + (pts[i + 1].y - pts[i].y) * f;
  return (
    <section className="card" aria-label="Simulated delivery tracking">
      <h3>Delivery progress</h3>
      <p className="sim"><strong>Simulated.</strong> {data.label}</p>
      <svg viewBox="0 0 100 100" role="img" aria-label={`Simulated route, ${data.progress}% complete`} className="map">
        <polyline points={path} fill="none" stroke="var(--line)" strokeWidth="1.6" strokeDasharray="2 2" />
        {pts.map((p, k) => <circle key={k} cx={p.x} cy={p.y} r="1.8" fill={k === 0 || k === seg ? 'var(--leaf)' : 'var(--line)'} />)}
        <circle cx={mx} cy={my} r="3.2" fill="var(--skin)" stroke="#fff" strokeWidth="1" />
      </svg>
      <p><strong>{data.progress}%</strong> of the sample route</p>
    </section>
  );
}
