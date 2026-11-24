'use client';
import { useState } from 'react';
import { api } from '@/lib/api';
import { useAction, useLoad } from '@/lib/useAsync';

export default function ProductsTab() {
  const { data, error, reload } = useLoad(() => api('/admin/products'));
  const { busy, error: actionError, run } = useAction();
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [editing, setEditing] = useState(null);   // { id, name, description, components: Set(ids) }
  const done = async () => { await reload(); };

  const toggleComp = (cid) => setEditing((e) => { const s = new Set(e.components); s.has(cid) ? s.delete(cid) : s.add(cid); return { ...e, components: s }; });

  return (
    <>
      <form className="card" onSubmit={(e) => { e.preventDefault(); run(async () => { await api('/admin/products', { method: 'POST', body: { name, description } }); setName(''); setDescription(''); await done(); }); }}>
        <h3>Add product</h3>
        <label>Name<input required value={name} onChange={(e) => setName(e.target.value)} /></label>
        <label>Description<input value={description} onChange={(e) => setDescription(e.target.value)} /></label>
        <button disabled={busy}>Add product</button>
      </form>
      {(error || actionError) && <p className="error" role="alert">{error || actionError}</p>}
      {(data || []).map((p) => (
        <article className="card" key={p.id}>
          <h3>{p.name} {!p.is_active && <span className="pill bad">inactive</span>}</h3>
          <p>{p.description}</p>
          {p.components.length > 0 && <p className="muted">Includes: {p.components.map((c) => c.name).join(', ')}</p>}
          {editing?.id === p.id ? (
            <div>
              <label>Name<input value={editing.name} onChange={(e) => setEditing({ ...editing, name: e.target.value })} /></label>
              <label>Description<input value={editing.description} onChange={(e) => setEditing({ ...editing, description: e.target.value })} /></label>
              <fieldset><legend>Bundle contents</legend>
                {data.filter((o) => o.id !== p.id).map((o) => <label key={o.id} className="inline"><input type="checkbox" checked={editing.components.has(o.id)} onChange={() => toggleComp(o.id)} /> {o.name}</label>)}
              </fieldset>
              <div className="row">
                <button disabled={busy} onClick={() => run(async () => { await api(`/admin/products/${p.id}`, { method: 'PUT', body: { name: editing.name, description: editing.description, components: [...editing.components].map((componentId) => ({ componentId, quantity: 1 })) } }); setEditing(null); await done(); })}>Save</button>
                <button className="alt" onClick={() => setEditing(null)}>Cancel</button>
              </div>
            </div>
          ) : (
            <div className="row">
              <button className="alt" onClick={() => setEditing({ id: p.id, name: p.name, description: p.description, components: new Set(p.components.map((c) => c.component_id)) })}>Edit</button>
              <button className="alt" disabled={busy} onClick={() => run(async () => { await api(`/admin/products/${p.id}/active`, { method: 'PATCH', body: { active: !p.is_active } }); await done(); })}>{p.is_active ? 'Deactivate' : 'Reactivate'}</button>
              <button className="danger" disabled={busy} onClick={() => { if (confirm(`Delete ${p.name}? This cannot be undone.`)) run(async () => { await api(`/admin/products/${p.id}`, { method: 'DELETE' }); await done(); }); }}>Delete</button>
            </div>
          )}
        </article>
      ))}
    </>
  );
}
