import { createContext, useContext, useState } from 'react'
import { api, isDemo } from '../utils/api'

const AuthContext = createContext(null)
const sessionKey = isDemo ? 'eventline-demo-session' : 'eventline-session'

function savedSession() {
  try {
    const session = JSON.parse(sessionStorage.getItem(sessionKey))
    if (!session || (!isDemo && (!session.token || session.expiresAt <= Date.now()))) return null
    return session
  } catch {
    return null
  }
}

function liveSession(response) {
  const payload = response.token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
  const claims = JSON.parse(atob(payload))
  return { name: response.name, email: response.email, role: claims.role, token: response.token, expiresAt: claims.exp * 1000 }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(savedSession)

  function update(session) {
    if (session) sessionStorage.setItem(sessionKey, JSON.stringify(session))
    else sessionStorage.removeItem(sessionKey)
    setUser(session)
  }

  const login = async (email, password) => update(liveSession(await api.login({ email, password })))
  const register = async (name, email, password) => update(liveSession(await api.register({ name, email, password })))
  const selectDemoRole = (role) => {
    if (isDemo) update({ role, name: role === 'ORGANIZER' ? 'Demo organizer' : 'Demo attendee' })
  }

  return (
    <AuthContext.Provider value={{ user, login, register, selectDemoRole, logout: () => update(null) }}>
      {children}
    </AuthContext.Provider>
  )
}

// oxlint-disable-next-line react/only-export-components
export function useAuth() {
  return useContext(AuthContext)
}
