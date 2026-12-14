import { Link, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import EventCard from '../components/EventCard'
import { categories, eventPhoto } from '../data/events'
import { readDemo } from '../data/demo'
import { api, isDemo } from '../utils/api'
import { useResource } from '../utils/useResource'
import { formatEventDate } from '../utils/formatDate'

const categoryIcons = { Music: '♫', Technology: '⌘', Arts: '✳', Business: '↗', Design: '◐' }
const readEvents = (signal) => isDemo ? readDemo().events.filter((event) => event.published !== false) : api.listEvents(signal)

export default function Home() {
  const navigate = useNavigate()
  const [search, setSearch] = useState('')
  const { data, error } = useResource('home', readEvents)
  const event = data?.[0]

  function submit(event) {
    event.preventDefault()
    navigate(search.trim() ? '/events?' + new URLSearchParams({ q: search.trim() }) : '/events')
  }

  return (
    <>
      <section className="hero" aria-labelledby="hero-title">
        <div className="shell hero-grid">
          <div className="hero-content">
            <p className="hero-kicker"><span /> FIND YOUR NEXT EVENT</p>
            <h1 id="hero-title">Go where the<br /><em>good stuff</em> is.</h1>
            <p className="hero-copy">Discover concerts, tech talks, creative workshops and more. Your next great night starts here.</p>
            <form className="hero-search" role="search" onSubmit={submit}>
              <label className="sr-only" htmlFor="home-search">Search events</label>
              <span className="search-mark" aria-hidden="true">⌕</span>
              <input id="home-search" value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search events, cities or venues" />
              <button type="submit" className="button button-primary">Explore <span aria-hidden="true">→</span></button>
            </form>
          </div>
          <div className="hero-photo">
            <img src={eventPhoto({ category: 'Music' })} alt="Concertgoers facing a brightly lit stage" width="1200" height="800" fetchPriority="high" />
            {event && <Link to={'/events/' + event.id} className="hero-feature">
              <div><small>FEATURED EVENT</small><strong>{event.title}</strong><span>{formatEventDate(event.date)}{event.city ? ' · ' + event.city : ''}</span></div>
              <span className="hero-feature-arrow" aria-hidden="true">↗</span>
            </Link>}
          </div>
        </div>
      </section>
      <div className="shell home-sections">
        <section aria-labelledby="categories-heading">
          <div className="section-heading"><h2 id="categories-heading">Browse by category</h2></div>
          <div className="category-list">
            {categories.map((category) => <Link key={category} to={'/events?' + new URLSearchParams({ category })}><span aria-hidden="true">{categoryIcons[category]}</span>{category}</Link>)}
          </div>
        </section>
        <section aria-labelledby="featured-heading">
          <div className="section-heading"><h2 id="featured-heading">Featured events</h2><Link className="text-link" to="/events">View all events <span aria-hidden="true">→</span></Link></div>
          {error ? <p className="notice" role="alert">{error}</p> : !data ? <p role="status">Loading events…</p> : data.length
            ? <div className="events-grid">{data.slice(0, 3).map((item) => <EventCard key={item.id} event={item} />)}</div>
            : <p className="notice">There are no published events yet.</p>}
        </section>
      </div>
    </>
  )
}
