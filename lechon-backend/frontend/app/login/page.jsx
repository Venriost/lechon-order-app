'use client';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { Header } from '@/components/Protected';
import { api } from '@/lib/api';
import { getSupabase } from '@/lib/supabase';

export default function Login() {
  const router = useRouter();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault(); setBusy(true); setError(null);
    try {
      const { error: authError } = await getSupabase().auth.signInWithPassword({ email, password });
      if (authError) throw new Error(authError.message);
      try {
        const me = await api('/me');
        router.push(me.role === 'customer' ? '/orders' : '/dashboard');   // redirect by role
      } catch (e2) {
        await getSupabase().auth.signOut();
        throw new Error(e2.status === 403 ? 'This account is deactivated. Contact the shop.' : e2.message);
      }
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  }

  return (
    <>
      <Header />
      <main>
        <h1>Log in</h1>
        <form className="card" onSubmit={submit}>
          <label>Email<input type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} /></label>
          <label>Password<input type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} /></label>
          {error && <p className="error" role="alert">{error}</p>}
          <button disabled={busy}>{busy ? 'Logging in…' : 'Log in'}</button>
        </form>
        <p>New here? <Link href="/register">Create an account</Link></p>
      </main>
    </>
  );
}
