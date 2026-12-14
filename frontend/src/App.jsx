import { Link, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './contexts/AuthContext'
import Navbar from './components/Navbar'
import Home from './pages/Home'
import Events from './pages/Events'
import EventDetails from './pages/EventDetails'
import Login from './pages/Login'
import Register from './pages/Register'
import Organizer from './pages/Organizer'
import Tickets from './pages/Tickets'
import { isDemo } from './utils/api'

export default function App() {
  return (
    <AuthProvider>
      <a className="skip-link" href="#main-content" onClick={(event) => {
        event.preventDefault()
        document.getElementById('main-content').focus()
      }}>Skip to content</a>
      <Navbar />
      <main id="main-content" tabIndex={-1}>
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/events" element={<Events />} />
          <Route path="/events/:id" element={<EventDetails />} />
          <Route path="/tickets" element={<Tickets />} />
          <Route path="/organizer" element={<Organizer />} />
          <Route path="/login" element={isDemo ? <Navigate to="/events" replace /> : <Login />} />
          <Route path="/register" element={isDemo ? <Navigate to="/events" replace /> : <Register />} />
          <Route path="*" element={<div className="shell page empty-state"><h1>Page not found</h1><Link className="button button-primary" to="/events">Explore events</Link></div>} />
        </Routes>
      </main>
      <footer className="site-footer"><div className="shell"><span>Eventline</span><a href="https://github.com/Sundaram04/event-booking-platform">Project on GitHub ↗</a></div></footer>
    </AuthProvider>
  )
}
