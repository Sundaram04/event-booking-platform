import { Link, Navigate, useLocation } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { roleHome, roleLabels } from '../data/demoAccounts'

export default function RequireRole({ role, children }) {
  const { user } = useAuth()
  const { pathname } = useLocation()
  if (!user) return <Navigate to="/login" state={{ from: pathname, role }} replace />
  if (user.role === role) return children
  return (
    <div className="shell page">
      <div className="empty-state">
        <h1>{roleLabels[role]} access required</h1>
        <p>You are signed in as {roleLabels[user.role].toLowerCase()}.</p>
        <Link className="button button-primary" to={roleHome[user.role]}>Go to my workspace</Link>
      </div>
    </div>
  )
}
