import { useCallback } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { readDemo } from '../data/demo'
import { api, isDemo } from '../utils/api'
import { formatEventDate, formatPrice } from '../utils/formatDate'
import { useResource } from '../utils/useResource'

export default function Tickets() {
  const { user } = useAuth()
  const token = user?.token
  const load = useCallback((signal) => {
    if (isDemo) return readDemo().tickets
    return token ? api.tickets(token, signal) : []
  }, [token])
  const { data, error } = useResource(isDemo ? 'demo' : token, load)

  return (
    <div className="shell page">
      <div className="page-title"><h1>My tickets</h1>{isDemo && <p>Demo tickets saved in this browser.</p>}</div>
      {!isDemo && !user ? <div className="empty-state"><h2>Sign in to see your tickets</h2><Link className="button button-primary" to="/login" state={{ from: '/tickets' }}>Sign in</Link></div>
        : error ? <p className="notice" role="alert">{error}</p>
        : !data ? <p role="status">Loading tickets…</p>
        : !data.length ? <div className="empty-state"><h2>You haven’t booked any events yet.</h2><Link className="button button-primary" to="/events">Explore events</Link></div>
        : <div className="tickets-list">{data.map((ticket) => <article className="ticket" key={ticket.id}>
          <div><span className="category-tag">{ticket.status === 'CONFIRMED' ? 'Confirmed' : ticket.status}</span>
            <h2><Link to={'/events/' + ticket.eventId}>{ticket.eventTitle || 'Event ' + ticket.eventId}</Link></h2>
            <p>{ticket.seatsBooked} {ticket.seatsBooked === 1 ? 'ticket' : 'tickets'} · Booked {formatEventDate(ticket.bookedAt)}</p>
          </div>
          <div className="ticket-reference"><span>Booking reference</span><strong>{String(ticket.id).slice(0, 8)}</strong>{ticket.total !== undefined && <span>{formatPrice(ticket.total)}</span>}</div>
        </article>)}</div>}
    </div>
  )
}
