'use client';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { api } from '@/lib/api';
import { getSupabase } from '@/lib/supabase';

export function SimNote({ children }) {
  return <p className="sim" role="note"><strong>Simulation.</strong> {children || 'Payment, ID verification, delivery and GPS are demo flows. No money moves and no real identity is checked.'}</p>;
}

export function Header({ profile }) {
  const router = useRouter();
  const path = usePathname();
  const staff = profile && profile.role !== 'customer';
  const link = (href, label) => <Link href={href} aria-current={path === href ? 'page' : undefined}>{label}</Link>;
  return (
    <header className="top">
      <Link href="/" className="brand">Lechon</Link>
      <nav>
        {!profile && <>{link('/login', 'Log in')}{link('/register', 'Register')}</>}
        {profile && !staff && <>{link('/order', 'Order')}{link('/orders', 'My orders')}</>}
        {staff && link('/dashboard', 'Dashboard')}
        {profile && <button className="linklike" onClick={async () => { await getSupabase().auth.signOut(); router.push('/'); }}>Log out</button>}
      </nav>
    </header>
  );
}

/** Guards a page: requires login, optionally specific roles. Renders children(profile). */
export default function Protected({ roles, children }) {
  const router = useRouter();
  const [s, setS] = useState({ loading: true });
  useEffect(() => {
    let alive = true;
    (async () => {
      try {
        const { data } = await getSupabase().auth.getSession();
        if (!data.session) { router.replace('/login'); return; }
        const profile = await api('/me');
        if (alive) setS({ loading: false, profile });
      } catch (e) {
        if (alive) setS({ loading: false, error: e.status === 403 ? 'This account is deactivated or has no access. Contact the shop.' : e.message });
      }
    })();
    return () => { alive = false; };
  }, [router]);

  if (s.loading) return <><Header /><main><p className="muted">Loading…</p></main></>;
  if (s.error) return <><Header /><main><p className="error" role="alert">{s.error}</p></main></>;
  if (roles && !roles.includes(s.profile.role)) {
    return <><Header profile={s.profile} /><main><p className="error" role="alert">You do not have access to this page.</p></main></>;
  }
  return <><Header profile={s.profile} /><main>{children(s.profile)}</main><footer className="foot"><SimNote /></footer></>;
}
