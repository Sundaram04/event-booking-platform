import { useCallback, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { bookDemo, readDemo } from '../data/demo'
import { eventPhoto } from '../data/events'
import { api, isDemo } from '../utils/api'
import { formatEventDate, formatPrice, formatTime, localDate } from '../utils/formatDate'
import { useResource } from '../utils/useResource'

export default function EventDetails() {
  const { id } = useParams()
  const load = useCallback((signal) => {
    if (!isDemo) return api.event(id, signal)
    const event = readDemo().events.find((item) => item.id === id)
    if (!event || event.published === false) throw new Error('This event could not be found.')
    return event
  }, [id])
  const { data, error } = useResource(id, load)
  return (
    <div className="shell page detail-page">
      <Link to="/events" className="text-link">← Back to events</Link>
      {error ? <div className="empty-state" role="alert"><h1>Event unavailable</h1><p>{error}</p></div> : !data
        ? <p role="status">Loading event…</p>
        : <EventContent key={id} event={data} />}
    </div>
  )
}

function EventContent({ event }) {
  const { user } = useAuth()
  const [quantity, setQuantity] = useState(1)
  const [ticket, setTicket] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const attempt = useRef(null)
  const inFlight = useRef(false)
  const past = event.date < localDate()
  const soldOut = event.availableSeats < 1
  const max = Math.min(event.availableSeats, 10)

  async function reserve(submit) {
    submit.preventDefault()
    if (inFlight.current || past || soldOut || user?.role !== 'USER') return
    inFlight.current = true
    setBusy(true)
    setError('')
    if (attempt.current?.quantity !== quantity) attempt.current = { quantity, key: crypto.randomUUID() }
    try {
      const booking = isDemo
        ? await bookDemo(event.id, quantity, attempt.current.key)
        : await api.book(event.id, quantity, attempt.current.key, user.token)
      setTicket(booking)
    } catch (problem) {
      setError(problem.message)
    } finally {
      inFlight.current = false
      setBusy(false)
    }
  }

  return (
    <div className="detail-grid">
      <article>
        <div className="detail-cover"><img src={eventPhoto(event)} alt="" width="900" height="520" /></div>
        <p className="category-tag">{event.category || 'Event'}</p>
        <h1>{event.title}</h1>
        <div className="detail-meta">
          <span>{formatEventDate(event.date)}{event.time && ' · ' + formatTime(event.time)}</span>
          <span>{[event.location, event.city].filter(Boolean).join(', ')}</span>
        </div>
        {event.description && <section className="about-event"><h2>About this event</h2><p>{event.description}</p></section>}
      </article>
      <aside className="checkout">
        {ticket ? <div role="status" className="confirmation">
          <span className="confirmation-icon" aria-hidden="true">✓</span>
          <h2>{isDemo ? 'Demo booking confirmed' : 'Booking confirmed'}</h2>
          <p>{ticket.seatsBooked} {ticket.seatsBooked === 1 ? 'ticket' : 'tickets'} for {event.title}.</p>
          <p className="reference">Reference {String(ticket.id).slice(0, 8)}</p>
          <Link className="button button-primary" to="/tickets">View my tickets <span aria-hidden="true">→</span></Link>
        </div> : (
          <>
            <h2>Tickets</h2>
            <p className="ticket-price"><strong>{formatPrice(event.price)}</strong>{event.price > 0 && ' per ticket'}</p>
            <p className="availability">{past ? 'This event has ended' : soldOut ? 'Sold out' : event.availableSeats + ' seats available'}</p>
            {!past && !soldOut && (
              !user
                ? <Link className="button button-primary full" to="/login" state={{ from: '/events/' + event.id, role: 'USER' }}>Sign in to book</Link>
                : user.role !== 'USER' ? <p className="checkout-note">Sign in as an attendee to book tickets.</p>
                : <form onSubmit={reserve}>
                    <label className="quantity-label" htmlFor="ticket-quantity">Quantity</label>
                    <select id="ticket-quantity" value={quantity} disabled={busy} onChange={(change) => setQuantity(Number(change.target.value))}>
                      {Array.from({ length: max }, (_, index) => <option key={index + 1}>{index + 1}</option>)}
                    </select>
                    <div className="total"><span>Total</span><strong>{formatPrice(event.price * quantity)}</strong></div>
                    {error && <p className="form-error" role="alert">{error}</p>}
                    <button className="button button-primary full" disabled={busy}>{busy ? 'Reserving…' : isDemo ? 'Confirm demo booking' : 'Confirm booking'}</button>
                    {isDemo && <p className="checkout-note">Simulated booking. Your tickets are saved in this browser.</p>}
                  </form>
            )}
          </>
        )}
      </aside>
    </div>
  )
}
