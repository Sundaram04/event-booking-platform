import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { isDemo } from '../utils/api'
import { roleLabels } from '../data/demoAccounts'

export default function Navbar() {
  const { user, logout } = useAuth()
  return (
    <header className="site-header">
      <div className="shell nav-shell">
        <Link to="/" className="brand"><span className="brand-symbol" aria-hidden="true">↗</span>eventline<span>.</span></Link>
        <nav className="site-nav" aria-label="Main navigation">
          <NavLink to="/events">Explore</NavLink>
          {(!user || user.role === 'USER') && <NavLink to="/tickets">My tickets</NavLink>}
          {user?.role === 'ORGANIZER' && <NavLink to="/organizer">Organizer</NavLink>}
          {user?.role === 'ADMIN' && <NavLink to="/admin">Admin</NavLink>}
        </nav>
        <div className="nav-end">
          {isDemo && <span className="demo-badge"><span /> Demo mode</span>}
          {user
            ? <><span className="nav-role">{roleLabels[user.role]}</span><button className="button button-outline" onClick={logout}>Sign out</button></>
            : <Link className="button button-outline" to="/login">Sign in</Link>}
        </div>
      </div>
    </header>
  )
}
