import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'

export default function Login() {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const { login } = useAuth()
  const navigate = useNavigate()
  const { state } = useLocation()

  async function submit(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      await login(fields.get('email').trim(), fields.get('password'))
      navigate(state?.from || '/events', { replace: true })
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  return <div className="page auth-page">
    <h1>Sign in</h1>
    <form className="auth-form" onSubmit={submit}>
      {error && <p className="form-error" role="alert">{error}</p>}
      <label>Email<input type="email" name="email" autoComplete="username" required /></label>
      <label htmlFor="password">Password</label>
      <div className="password-input"><input id="password" type={showPassword ? 'text' : 'password'} name="password" autoComplete="current-password" required />
        <button type="button" className="password-toggle" onClick={() => setShowPassword((current) => !current)}>{showPassword ? 'Hide' : 'Show'}</button></div>
      <button className="button button-primary" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</button>
    </form>
    <p className="auth-link">New to Eventline? <Link to="/register" state={state}>Create an account</Link></p>
  </div>
}
