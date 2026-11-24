'use client';
import { useCallback, useEffect, useState } from 'react';

/** Loads data and exposes reload + error. */
export function useLoad(fn, deps = []) {
  const [state, setState] = useState({ loading: true, data: null, error: null });
  const load = useCallback(async () => {
    try { setState({ loading: false, data: await fn(), error: null }); }
    catch (e) { setState({ loading: false, data: null, error: e.message }); }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
  useEffect(() => { load(); }, [load]);
  return { ...state, reload: load };
}

/** Wraps an action with busy + error + notice state. */
export function useAction() {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState(null);
  const run = async (fn, okMessage) => {
    setBusy(true); setError(null); setNotice(null);
    try { const r = await fn(); if (okMessage) setNotice(okMessage); return r; }
    catch (e) { setError(e.message); return undefined; }
    finally { setBusy(false); }
  };
  return { busy, error, notice, run };
}
