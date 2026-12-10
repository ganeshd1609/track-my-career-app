import { Fragment, useEffect, useRef, useState, type ReactNode } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import type { Session } from '@supabase/supabase-js'
import { recoveryKey, supabase } from '../lib/auth'
import { completeCallback } from '../lib/authCallback'
import { AuthPage } from '../pages/AuthPage'

function Callback() {
  const navigate = useNavigate()
  const pending = useRef<Promise<string> | null>(null)
  const [failed, setFailed] = useState(false)
  useEffect(() => {
    if (!supabase) return
    let active = true
    if (!pending.current) {
      const url = new URL(window.location.href)
      window.history.replaceState(window.history.state, '', '/auth/callback')
      pending.current = completeCallback(url, supabase.auth).then(session => {
        if (url.searchParams.get('type') === 'recovery') sessionStorage.setItem(recoveryKey, session.user.id)
        return sessionStorage.getItem(recoveryKey) === session.user.id ? '/reset-password' : '/'
      })
    }
    void pending.current.then(path => { if (active) navigate(path, { replace: true }) }, () => { if (active) setFailed(true) })
    return () => { active = false }
  }, [navigate])
  return <AuthPage status={failed ? 'This sign-in link is invalid or expired. Request a new link and open it in the same browser.' : 'Finishing sign-in…'} retry={failed} />
}

function SignOut() {
  const [failed, setFailed] = useState(false)
  const pending = useRef<ReturnType<NonNullable<typeof supabase>['auth']['signOut']> | null>(null)
  useEffect(() => {
    let active = true
    pending.current ??= supabase!.auth.signOut({ scope: 'local' })
    void pending.current.then(({ error }) => { if (error && active) setFailed(true) }, () => { if (active) setFailed(true) })
    return () => { active = false }
  }, [])
  return <AuthPage status={failed ? 'Unable to sign out. Check your connection, then reload this page to retry.' : 'Signing out…'} />
}

export function AuthGuard({ children }: { children: ReactNode }) {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [session, setSession] = useState<Session | null | undefined>(undefined)
  useEffect(() => {
    if (!supabase) return
    const { data } = supabase.auth.onAuthStateChange((event, next) => {
      if (event === 'PASSWORD_RECOVERY' && next) sessionStorage.setItem(recoveryKey, next.user.id)
      if (event === 'SIGNED_OUT') sessionStorage.removeItem(recoveryKey)
      setSession(next)
    })
    return () => data.subscription.unsubscribe()
  }, [])
  if (supabase && session === undefined) return <AuthPage status="Checking your session…" />
  if (pathname === '/auth/callback') return supabase ? <Callback /> : <AuthPage status="Authentication is not configured." retry />
  if (session?.user.id && session.access_token) {
    if (pathname === '/signout') return <SignOut />
    if (sessionStorage.getItem(recoveryKey) === session.user.id) {
      return pathname === '/reset-password' ? <AuthPage key={session.user.id} mode="reset" onReset={() => { sessionStorage.removeItem(recoveryKey); navigate('/', { replace: true }) }} /> : <Navigate to="/reset-password" replace />
    }
    if (['/login', '/signup', '/forgot-password', '/reset-password'].includes(pathname)) return <Navigate to="/" replace />
    return <Fragment key={session.user.id}>{children}</Fragment>
  }
  if (pathname === '/login') return <AuthPage key="login" />
  if (pathname === '/signup') return <AuthPage key="signup" mode="signup" />
  if (pathname === '/forgot-password') return <AuthPage key="forgot" mode="forgot" />
  return <Navigate to="/login" replace />
}
