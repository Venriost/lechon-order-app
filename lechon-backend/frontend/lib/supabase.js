import { createClient } from '@supabase/supabase-js';

let client;
/** Browser client. Uses the PUBLIC anon key only; the service-role key lives on the Spring Boot server. */
export function getSupabase() {
  if (!client) {
    const url = process.env.NEXT_PUBLIC_SUPABASE_URL;
    const key = process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY;
    if (!url || !key) throw new Error('Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_ANON_KEY');
    client = createClient(url, key);
  }
  return client;
}
