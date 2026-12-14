import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { isDemo } from '../utils/api'

export function Brand() {
  return <Link to="/" className="brand"><span className="brand-symbol" aria-hidden="true">↗</span>eventline<span>.</span></Link>
}

export default function Navbar() {
  const { user, logout } = useAuth()
  const canOrganize = isDemo || ['ORGANIZER', 'ADMIN'].includes(user?.role)
  return (
    <header className="site-header">
      <div className="shell nav-shell">
        <Brand />
        <nav className="site-nav" aria-label="Main navigation">
          <NavLink to="/events">Explore</NavLink>
          <NavLink to="/tickets">My tickets</NavLink>
          {canOrganize && <NavLink to="/organizer">Organizer</NavLink>}
        </nav>
        <div className="nav-end">
          {isDemo
            ? <span className="demo-badge"><span /> Demo mode</span>
            : user
              ? <button className="button button-outline" onClick={logout}>Sign out</button>
              : <Link className="button button-outline" to="/login">Sign in</Link>}
        </div>
      </div>
    </header>
  )
}
