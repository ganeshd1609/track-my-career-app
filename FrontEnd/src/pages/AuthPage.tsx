import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, Eye, EyeOff, LockKeyhole, Mail } from 'lucide-react'
import { callbackUrl, supabase } from '../lib/auth'
import { AuthBackdrop } from '../components/AuthBackdrop'
import './AuthPage.css'

type Mode = 'login' | 'signup' | 'forgot' | 'reset'
const copy = {
  login: ['Welcome back', 'Sign in to your career workspace.', 'Sign in'],
  signup: ['Create your account', 'Track your applications in one place.', 'Create account'],
  forgot: ['Forgot your password?', 'Enter your email to receive a recovery link.', 'Send recovery email'],
  reset: ['Set a new password', 'Choose a new password for your workspace.', 'Save new password'],
}

export function AuthPage({ mode = 'login', status, retry, onReset }: { mode?: Mode; status?: string; retry?: boolean; onReset?: () => void }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [visible, setVisible] = useState(false)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')
  const [title, subtitle, action] = copy[mode]
  const credentials = mode === 'login' || mode === 'signup'

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!supabase || busy) return
    setBusy(true); setError(''); setNotice('')
    const auth = supabase.auth
    try {
      if (mode === 'forgot') {
        const result = await auth.resetPasswordForEmail(email.trim(), { redirectTo: callbackUrl() })
        if (result.error) throw result.error
        setNotice('If the account exists, a recovery link is on its way. Open it in this browser.')
      } else if (mode === 'reset') {
        const result = await auth.updateUser({ password })
        if (result.error) throw result.error
        onReset?.()
      } else if (mode === 'signup') {
        const result = await auth.signUp({ email: email.trim(), password, options: { emailRedirectTo: callbackUrl() } })
        if (result.error) throw result.error
        if (!result.data.session) setNotice('Check your email and open the confirmation link in this browser to continue.')
      } else {
        const result = await auth.signInWithPassword({ email: email.trim(), password })
        if (result.error) throw result.error
      }
    } catch (e) { setError(e instanceof Error ? e.message : 'Unable to complete the request. Please try again.') }
    finally { setBusy(false) }
  }

  const google = async () => {
    if (!supabase || busy) return
    setBusy(true); setError(''); setNotice('')
    try {
      const { error } = await supabase.auth.signInWithOAuth({ provider: 'google', options: { redirectTo: callbackUrl(), queryParams: { prompt: 'select_account' } } })
      if (error) throw error
    } catch { setError('Google sign-in could not start. Please try again.'); setBusy(false) }
  }

  return <main className="auth-screen">
    <AuthBackdrop />
    <header className="auth-header"><strong>Track My Career</strong>{!status && mode !== 'reset' && <Link to={mode === 'login' ? '/signup' : '/login'}>{mode === 'login' ? 'New account? Sign up' : 'Have an account? Sign in'} →</Link>}</header>
    <section className="auth-panel" aria-labelledby="auth-title">
      <span className="auth-mark" aria-hidden="true">T</span>
      <h1 id="auth-title">{status ? 'Track My Career' : title}</h1>
      <p role={status ? 'status' : undefined}>{status || subtitle}</p>
      {status ? retry && <Link className="auth-link" to="/login" replace>Return to sign in</Link> : <>
        <form onSubmit={submit}>
          {mode !== 'reset' && <label className="auth-field"><span className="sr-only">Email address</span><Mail size={17} aria-hidden="true" /><input type="email" autoComplete="email" required value={email} onChange={e => setEmail(e.target.value)} placeholder="Email address" /></label>}
          {mode !== 'forgot' && <div className="auth-field auth-password"><label className="sr-only" htmlFor="auth-password">Password</label><LockKeyhole size={17} aria-hidden="true" /><input id="auth-password" placeholder="Password" type={visible ? 'text' : 'password'} required minLength={mode === 'login' ? undefined : 6} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} value={password} onChange={e => setPassword(e.target.value)} /><button type="button" aria-label={visible ? 'Hide password' : 'Show password'} aria-pressed={visible} onClick={() => setVisible(!visible)}>{visible ? <EyeOff size={18} /> : <Eye size={18} />}</button></div>}
          {mode === 'login' && <Link className="auth-forgot" to="/forgot-password">Forgot password?</Link>}
          {error && <span className="auth-error" role="alert">{error}</span>}{notice && <span role="status" className="auth-notice">{notice}</span>}
          {!supabase && <span role="alert" className="auth-error">Authentication is not configured. Contact the workspace administrator.</span>}
          <button className="auth-primary" disabled={busy || !supabase}>{busy ? 'Please wait…' : action} <ArrowRight size={15} aria-hidden="true" /></button>
        </form>
        {credentials && <><div className="auth-divider">or</div><button type="button" className="auth-google" disabled={busy || !supabase} onClick={google}><b aria-hidden="true">G</b> Continue with Google</button></>}
      </>}
    </section>
    <footer className="auth-footer">Your next career chapter starts here.</footer>
  </main>
}
