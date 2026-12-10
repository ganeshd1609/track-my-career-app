import { createClient } from '@supabase/supabase-js'

function configuredClient() {
  const url = import.meta.env.VITE_SUPABASE_URL?.trim()
  const key = import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY?.trim() || import.meta.env.VITE_SUPABASE_ANON_KEY?.trim()
  if (!url || !key) return null
  try {
    const endpoint = new URL(url)
    if (endpoint.protocol !== 'https:' && !(endpoint.protocol === 'http:' && ['localhost', '127.0.0.1', '[::1]'].includes(endpoint.hostname))) return null
    if (!key.startsWith('sb_publishable_') && JSON.parse(atob(key.split('.')[1])).role !== 'anon') return null
    return createClient(url, key, { auth: { flowType: 'pkce', detectSessionInUrl: false } })
  } catch {
    return null
  }
}

export const supabase = configuredClient()
export const callbackUrl = () => new URL('/auth/callback', window.location.origin).href
export const recoveryKey = 'track-my-career:recovering-user'
