'use client';
import { useState } from 'react';
import { api } from '@/lib/api';
import { useAction, useLoad } from '@/lib/useAsync';

export default function AccountsTab({ profile }) {
  const { data, error, reload } = useLoad(() => api('/admin/accounts'));
  const { busy, error: actionError, notice, run } = useAction();
  const [f, setF] = useState({ email: '', password: '', firstName: '', lastName: '', phone: '', role: 'staff' });
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  return (
    <>
      <form className="card" onSubmit={(e) => { e.preventDefault(); run(async () => { await api('/admin/accounts', { method: 'POST', body: f }); setF({ ...f, email: '', password: '', firstName: '', lastName: '', phone: '' }); await reload(); }, 'Account created.'); }}>
        <h3>Add account</h3>
        <div className="grid2">
          <label>First name<input required value={f.firstName} onChange={set('firstName')} /></label>
          <label>Last name<input required value={f.lastName} onChange={set('lastName')} /></label>
          <label>Email<input required type="email" value={f.email} onChange={set('email')} /></label>
          <label>Temporary password (8+)<input required type="password" minLength={8} value={f.password} onChange={set('password')} /></label>
          <label>Phone<input value={f.phone} onChange={set('phone')} /></label>
          <label>Role<select value={f.role} onChange={set('role')}><option value="customer">Customer</option><option value="staff">Staff</option><option value="admin">Admin</option></select></label>
        </div>
        <button disabled={busy}>Create account</button>
      </form>
      {(error || actionError) && <p className="error" role="alert">{error || actionError}</p>}{notice && <p className="okmsg">{notice}</p>}
      <div className="scroll"><table>
        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th></th></tr></thead>
        <tbody>{(data || []).map((a) => {
          const me = a.id === profile.id;
          return (
            <tr key={a.id}>
              <td>{a.first_name} {a.last_name}</td><td>{a.email}</td>
              <td><select aria-label={`Role for ${a.email}`} disabled={me || busy} value={a.role} onChange={(e) => run(async () => { await api(`/admin/accounts/${a.id}/role`, { method: 'PATCH', body: { role: e.target.value } }); await reload(); })}>
                <option value="customer">customer</option><option value="staff">staff</option><option value="admin">admin</option></select></td>
              <td><span className={`pill ${a.is_active ? '' : 'bad'}`}>{a.is_active ? 'active' : 'deactivated'}</span></td>
              <td><div className="row">
                <button className="alt" disabled={me || busy} onClick={() => run(async () => { await api(`/admin/accounts/${a.id}/active`, { method: 'PATCH', body: { active: !a.is_active } }); await reload(); })}>{a.is_active ? 'Deactivate' : 'Reactivate'}</button>
                <button className="danger" disabled={me || busy} onClick={() => { if (confirm(`Remove ${a.email} and delete their ID images?`)) run(async () => { await api(`/admin/accounts/${a.id}`, { method: 'DELETE' }); await reload(); }, 'Account removed.'); }}>Remove</button>
              </div></td>
            </tr>);
        })}</tbody>
      </table></div>
    </>
  );
}
