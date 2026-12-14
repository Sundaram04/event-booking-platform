import { Link } from 'react-router-dom'
import { eventPhoto } from '../data/events'
import { formatEventDate, formatPrice } from '../utils/formatDate'

export default function EventCard({ event }) {
  const date = formatEventDate(event.date, { day: 'numeric', month: 'short' })
  const soldOut = event.availableSeats === 0

  return (
    <article className="event-card">
      <Link to={'/events/' + event.id} aria-label={'View details for ' + event.title}>
        <div className="card-cover">
          <img src={eventPhoto(event)} alt="" loading="lazy" width="600" height="360" />
          <span className="card-date">{date}</span>
          {soldOut && <span className="card-sold">Sold out</span>}
        </div>
        <div className="card-body">
          <span className="category-tag">{event.category || 'Event'}</span>
          <h3>{event.title}</h3>
          <p className="card-location">{[event.location, event.city].filter(Boolean).join(', ')}</p>
          <div className="card-footer"><strong>{formatPrice(event.price)}</strong><span aria-hidden="true">↗</span></div>
        </div>
      </Link>
    </article>
  )
}
