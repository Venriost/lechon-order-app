'use client';
import { useState } from 'react';
import { SimNote } from '@/components/Protected';
import { api } from '@/lib/api';
import { fmtDate } from '@/lib/format';
import { useAction, useLoad } from '@/lib/useAsync';

export default function IdsTab() {
  const [status, setStatus] = useState('pending');
  const { data, error, reload } = useLoad(() => api(`/admin/ids?status=${status}`), [status]);
  const { busy, error: actionError, run } = useAction();
  const [img, setImg] = useState({});
  const [reasons, setReasons] = useState({});

  const view = (id) => run(async () => { const r = await api(`/admin/ids/${id}/image-url`); setImg((m) => ({ ...m, [id]: r.url })); });
  const review = (id, approved) => run(async () => {
    await api(`/admin/ids/${id}/review`, { method: 'POST', body: { approved, reason: approved ? null : reasons[id] } });
    await reload();
  });

  return (
    <>
      <SimNote>ID review is simulated. Only dummy documents should be here. Image links expire after 60 seconds.</SimNote>
      <label>Show<select value={status} onChange={(e) => setStatus(e.target.value)}>
        <option value="pending">Waiting for review</option><option value="approved">Approved</option><option value="rejected">Rejected</option></select></label>
      {(error || actionError) && <p className="error" role="alert">{error || actionError}</p>}
      {data && data.length === 0 && <p className="muted">Nothing in this queue.</p>}
      {(data || []).map((v) => (
        <article className="card" key={v.id}>
          <h3>{v.customer_name} <span className="pill">{v.id_type_label}</span> {v.is_dummy && <span className="pill warn">dummy</span>}</h3>
          <p>Number {v.id_number_masked} · Submitted {fmtDate(v.created_at)}</p>
          {v.rejection_reason && <p className="error">Rejected: {v.rejection_reason}</p>}
          {img[v.id] ? <img className="docimg" src={img[v.id]} alt={`${v.id_type_label} submitted by ${v.customer_name}`} /> : <button className="alt" disabled={busy} onClick={() => view(v.id)}>View document</button>}
          {v.status === 'pending' && (
            <div style={{ marginTop: '.75rem' }}>
              <label>Reason (required to reject)<input value={reasons[v.id] || ''} onChange={(e) => setReasons({ ...reasons, [v.id]: e.target.value })} /></label>
              <div className="row"><button disabled={busy} onClick={() => review(v.id, true)}>Approve (simulated)</button><button className="danger" disabled={busy || !(reasons[v.id] || '').trim()} onClick={() => review(v.id, false)}>Reject</button></div>
            </div>
          )}
        </article>
      ))}
    </>
  );
}
