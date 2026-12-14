import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'

export default function Register() {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const { register } = useAuth()
  const navigate = useNavigate()
  const { state } = useLocation()

  async function submit(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    const name = fields.get('name').trim()
    const password = fields.get('password')
    if (!name || password !== fields.get('confirm')) {
      setError(!name ? 'Enter your name.' : 'Passwords do not match.')
      return
    }
    setBusy(true)
    setError('')
    try {
      await register(name, fields.get('email').trim(), password)
      navigate(state?.from || '/events', { replace: true })
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  return <div className="page auth-page">
    <h1>Create an account</h1>
    <form className="auth-form" onSubmit={submit}>
      {error && <p className="form-error" role="alert">{error}</p>}
      <label>Name<input name="name" autoComplete="name" required /></label>
      <label>Email<input type="email" name="email" autoComplete="username" required /></label>
      <label htmlFor="new-password">Password</label>
      <div className="password-input"><input id="new-password" type={showPassword ? 'text' : 'password'} name="password" autoComplete="new-password" minLength="8" required />
        <button type="button" className="password-toggle" onClick={() => setShowPassword((current) => !current)}>{showPassword ? 'Hide' : 'Show'}</button></div>
      <label>Confirm password<input type={showPassword ? 'text' : 'password'} name="confirm" autoComplete="new-password" required /></label>
      <button className="button button-primary" disabled={busy}>{busy ? 'Creating account…' : 'Create account'}</button>
    </form>
    <p className="auth-link">Already registered? <Link to="/login" state={state}>Sign in</Link></p>
  </div>
}
