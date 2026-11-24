'use client';
import { useState } from 'react';
import { api } from '@/lib/api';
import { fmtDate } from '@/lib/format';
import { useLoad } from '@/lib/useAsync';

export default function LogsTab() {
  const [q, setQ] = useState({ from: '', to: '', table: '', actor: '' });
  const qs = new URLSearchParams(Object.entries(q).filter(([, v]) => v)).toString();
  const { data, error } = useLoad(() => api('/admin/logs' + (qs ? `?${qs}` : '')), [qs]);
  const set = (k) => (e) => setQ({ ...q, [k]: e.target.value });
  return (
    <>
      <div className="grid2">
        <label>From<input type="date" value={q.from} onChange={set('from')} /></label>
        <label>To<input type="date" value={q.to} onChange={set('to')} /></label>
        <label>Table<select value={q.table} onChange={set('table')}><option value="">All</option>
          {['orders', 'quotes', 'deliveries', 'payments', 'products', 'profiles', 'id_verifications'].map((t) => <option key={t}>{t}</option>)}</select></label>
        <label>Actor ID<input placeholder="user uuid" value={q.actor} onChange={set('actor')} /></label>
      </div>
      {error && <p className="error">{error}</p>}
      <div className="scroll"><table>
        <thead><tr><th>When</th><th>Who</th><th>Action</th><th>Table</th></tr></thead>
        <tbody>{(data || []).map((l) => <tr key={l.id}><td>{fmtDate(l.created_at)}</td><td>{l.actor_name || l.actor_id || 'system'}</td><td>{l.action}</td><td>{l.table_name}</td></tr>)}</tbody>
      </table></div>
      {data && data.length === 0 && <p className="muted">No log entries match.</p>}
    </>
  );
}
