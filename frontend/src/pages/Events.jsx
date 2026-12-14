import { useSearchParams } from 'react-router-dom'
import EventCard from '../components/EventCard'
import { categories } from '../data/events'
import { readDemo } from '../data/demo'
import { api, isDemo } from '../utils/api'
import { useResource } from '../utils/useResource'

const loadEvents = (signal) => isDemo ? readDemo().events.filter((event) => event.published !== false) : api.listEvents(signal)

export default function Events() {
  const [params, setParams] = useSearchParams()
  const { data, error } = useResource('events', loadEvents)
  const query = params.get('q') || ''
  const category = params.get('category') || ''
  const city = params.get('city') || ''
  const sort = params.get('sort') || 'date'
  const cities = Array.from(new Set((data || []).map((event) => event.city).filter(Boolean))).sort()
  const visible = (data || []).filter((event) => {
    const text = [event.title, event.location, event.city, event.category, event.description].join(' ').toLowerCase()
    return text.includes(query.trim().toLowerCase()) && (!category || category === event.category) && (!city || city === event.city)
  })
  visible.sort((a, b) => sort === 'price' ? a.price - b.price : a.date.localeCompare(b.date))

  function update(key, value) {
    setParams((current) => {
      const next = new URLSearchParams(current)
      if (value) next.set(key, value)
      else next.delete(key)
      return next
    }, { replace: true })
  }

  return (
    <div className="shell page">
      <div className="page-title"><h1>Explore events</h1><p>Find something worth making plans for.</p></div>
      <div className="filters" role="search" aria-label="Filter events">
        <label>Search<input type="search" value={query} onChange={(e) => update('q', e.target.value)} placeholder="Events, cities or venues" /></label>
        {isDemo && <label>Category<select value={category} onChange={(e) => update('category', e.target.value)}>
          <option value="">All categories</option>{categories.map((name) => <option key={name}>{name}</option>)}
        </select></label>}
        {!!cities.length && <label>City<select value={city} onChange={(e) => update('city', e.target.value)}>
          <option value="">All cities</option>{cities.map((name) => <option key={name}>{name}</option>)}
        </select></label>}
        <label>Sort by<select value={sort} onChange={(e) => update('sort', e.target.value)}>
          <option value="date">Soonest first</option><option value="price">Lowest price</option>
        </select></label>
      </div>
      {error ? <p className="notice" role="alert">{error}</p> : !data ? <p role="status">Loading events…</p> : (
        <>
          <p className="results-count" role="status">{visible.length} {visible.length === 1 ? 'event' : 'events'} found</p>
          {visible.length
            ? <div className="events-grid">{visible.map((event) => <EventCard key={event.id} event={event} />)}</div>
            : <div className="empty-state"><h2>No matching events</h2><button className="button button-outline" onClick={() => setParams({})}>Clear filters</button></div>}
        </>
      )}
    </div>
  )
}
