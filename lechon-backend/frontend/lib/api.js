import { getSupabase } from './supabase';

const API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

/** Calls the Spring Boot API with the Supabase access token. Throws Error(message) with .status on failure. */
export async function api(path, { method = 'GET', body, form } = {}) {
  const { data } = await getSupabase().auth.getSession();
  const headers = {};
  if (data.session) headers.Authorization = `Bearer ${data.session.access_token}`;
  if (body) headers['Content-Type'] = 'application/json';
  let res;
  try {
    res = await fetch(API + path, { method, headers, body: form ?? (body ? JSON.stringify(body) : undefined) });
  } catch {
    throw new Error('Cannot reach the server. Check that the API is running.');
  }
  if (res.status === 204) return null;
  const json = await res.json().catch(() => null);
  if (!res.ok) {
    const e = new Error(json?.error || json?.message || `Request failed (${res.status})`);
    e.status = res.status;
    throw e;
  }
  return json;
}
