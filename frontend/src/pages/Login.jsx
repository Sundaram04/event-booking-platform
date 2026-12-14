import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { demoAccounts, roleHome } from '../data/demoAccounts'
import { isDemo } from '../utils/api'
import GoogleSignIn from '../components/GoogleSignIn'

export default function Login() {
  const { state } = useLocation()
  const preset = isDemo ? demoAccounts.find((account) => account.role === state?.role) : null
  const [email, setEmail] = useState(preset?.email || '')
  const [password, setPassword] = useState(preset?.password || '')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const { login, googleLogin } = useAuth()
  const navigate = useNavigate()

  async function signIn(authenticate) {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      const session = await authenticate()
      const returnPath = state?.role === session.role && /^\/(tickets|organizer|admin|events\/[^/]+)$/.test(state?.from) ? state.from : null
      navigate(returnPath || roleHome[session.role] || '/events', { replace: true })
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  return <div className={isDemo ? 'page shell login-layout' : 'page auth-page'}>
    <div>
      <h1>Sign in</h1>
      <form className="auth-form" onSubmit={(event) => { event.preventDefault(); void signIn(() => login(email, password)) }}>
        {error && <p className="form-error" role="alert">{error}</p>}
        <label>Email<input type="email" name="email" autoComplete={isDemo ? 'off' : 'username'} value={email} onChange={(event) => setEmail(event.target.value)} required /></label>
        <label htmlFor="password">Password</label>
        <div className="password-input"><input id="password" type={showPassword ? 'text' : 'password'} name="password" autoComplete={isDemo ? 'off' : 'current-password'} value={password} onChange={(event) => setPassword(event.target.value)} required />
          <button type="button" className="password-toggle" onClick={() => setShowPassword((current) => !current)}>{showPassword ? 'Hide' : 'Show'}</button></div>
        <button className="button button-primary" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</button>
        {!isDemo && <GoogleSignIn onCredential={(credential) => signIn(() => googleLogin(credential))} />}
      </form>
      {!isDemo && <p className="auth-link">New to Eventline? <Link to="/register" state={state}>Create an account</Link></p>}
    </div>
    {isDemo && <aside className="demo-accounts" aria-labelledby="demo-accounts-title">
      <h2 id="demo-accounts-title">Demo accounts</h2>
      <p>Use these test credentials for the public demo.</p>
      {demoAccounts.map((account) => <section key={account.role} className="demo-account">
        <h3>{account.label}</h3>
        <div><code>{account.email}</code><code>{account.password}</code></div>
        <button type="button" className="button button-outline" onClick={() => { setEmail(account.email); setPassword(account.password); setError('') }}>Use {account.label.toLowerCase()} credentials</button>
      </section>)}
    </aside>}
  </div>
}
