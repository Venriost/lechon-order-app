'use client';
import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { Header, SimNote } from '@/components/Protected';
import { api } from '@/lib/api';
import { getSupabase } from '@/lib/supabase';
import { useLoad } from '@/lib/useAsync';

const DUMMY = { birth_certificate: '/dummy-ids/dummy-birth-certificate.svg', other: '/dummy-ids/dummy-id.svg' };

export default function Register() {
  const router = useRouter();
  const { data: types } = useLoad(() => api('/id-types'));
  const [f, setF] = useState({ firstName: '', lastName: '', phone: '', birthdate: '', address: '', email: '', password: '', idNumber: '', consent: false });
  const [noBirthCert, setNoBirthCert] = useState(false);
  const [altType, setAltType] = useState('');
  const [file, setFile] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });
  const alternatives = (types || []).filter((t) => !t.is_primary);
  const idType = noBirthCert ? altType : 'birth_certificate';

  async function useDummy() {
    const res = await fetch(noBirthCert ? DUMMY.other : DUMMY.birth_certificate);
    const blob = await res.blob();
    setFile(new File([blob], 'dummy-document.svg', { type: 'image/svg+xml' }));
    if (!f.idNumber) setF((x) => ({ ...x, idNumber: 'DUMMY-0000-1234' }));
  }

  async function submit(e) {
    e.preventDefault(); setError(null);
    if (!f.consent) return setError('Please agree to the data privacy notice.');
    if (!idType) return setError('Choose which ID you are submitting.');
    if (!file) return setError('Attach a document, or use the dummy document for the demo.');
    setBusy(true);
    try {
      const sb = getSupabase();
      const { data, error: authError } = await sb.auth.signUp({
        email: f.email, password: f.password,
        options: { data: { first_name: f.firstName, last_name: f.lastName, phone: f.phone, birthdate: f.birthdate, address: f.address, privacy_consent: 'true' } },
      });
      if (authError) throw new Error(authError.message);
      if (!data.session) throw new Error('Account created. Confirm your email, then log in and submit your ID. (For the demo, turn off email confirmation in Supabase.)');
      const form = new FormData();
      form.append('idType', idType); form.append('idNumber', f.idNumber); form.append('file', file);
      await api('/ids', { method: 'POST', form });
      router.push('/orders');
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  }

  return (
    <>
      <Header />
      <main>
        <h1>Create an account</h1>
        <form onSubmit={submit}>
          <section className="card">
            <h2>About you</h2>
            <div className="grid2">
              <label>First name<input required value={f.firstName} onChange={set('firstName')} autoComplete="given-name" /></label>
              <label>Last name<input required value={f.lastName} onChange={set('lastName')} autoComplete="family-name" /></label>
              <label>Mobile number<input required type="tel" value={f.phone} onChange={set('phone')} autoComplete="tel" /></label>
              <label>Birthdate<input required type="date" value={f.birthdate} onChange={set('birthdate')} autoComplete="bday" /></label>
            </div>
            <label>Address<input required value={f.address} onChange={set('address')} autoComplete="street-address" /></label>
            <div className="grid2">
              <label>Email<input required type="email" value={f.email} onChange={set('email')} autoComplete="email" /></label>
              <label>Password (8+ characters)<input required type="password" minLength={8} value={f.password} onChange={set('password')} autoComplete="new-password" /></label>
            </div>
          </section>

          <section className="card">
            <h2>Valid ID</h2>
            <SimNote>ID checks are simulated. Use the dummy document below. Do not upload a real personal document.</SimNote>
            {!noBirthCert ? (
              <p>Please submit your <strong>Birth Certificate</strong>.</p>
            ) : (
              <label>Choose another approved ID
                <select required value={altType} onChange={(e) => setAltType(e.target.value)}>
                  <option value="">Select…</option>
                  {alternatives.map((t) => <option key={t.code} value={t.code}>{t.label}</option>)}
                </select>
              </label>
            )}
            <label className="inline"><input type="checkbox" checked={noBirthCert} onChange={(e) => { setNoBirthCert(e.target.checked); setAltType(''); setFile(null); }} /> I don&rsquo;t have one</label>
            <label>Document number<input required value={f.idNumber} onChange={set('idNumber')} /></label>
            <label>Document file (PNG, JPG, SVG or PDF)<input type="file" accept="image/png,image/jpeg,image/svg+xml,application/pdf" onChange={(e) => setFile(e.target.files[0] || null)} /></label>
            <div className="row"><button type="button" className="alt" onClick={useDummy}>Use dummy document</button>{file && <span className="pill">{file.name}</span>}</div>
          </section>

          <label className="inline"><input type="checkbox" checked={f.consent} onChange={set('consent')} /> I agree to the collection and use of my personal data to process orders (Data Privacy Act).</label>
          {error && <p className="error" role="alert">{error}</p>}
          <button disabled={busy}>{busy ? 'Creating account…' : 'Create account'}</button>
        </form>
      </main>
    </>
  );
}
