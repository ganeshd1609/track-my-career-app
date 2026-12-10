import type { SupabaseClient } from '@supabase/supabase-js'

export async function completeCallback(url: URL, auth: SupabaseClient['auth']) {
  const params = url.searchParams
  const fragment = new URLSearchParams(url.hash.slice(1))
  if (params.has('error') || fragment.has('error')) throw new Error('Link rejected')
  const code = params.get('code')
  const token = params.get('token_hash')
  const type = params.get('type')
  if (code && !token) {
    const flowId = params.get('sb_flow_id')
    const { data, error } = await auth.exchangeCodeForSession(code, flowId ? { flowId } : undefined)
    if (!error && data.session) return data.session
  } else if (!code && token && (type === 'recovery' || type === 'signup' || type === 'email')) {
    const { data, error } = await auth.verifyOtp({ token_hash: token, type })
    if (!error && data.session) return data.session
  }
  throw new Error('Invalid or expired link')
}
