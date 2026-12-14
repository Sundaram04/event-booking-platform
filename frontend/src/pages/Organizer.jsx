import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { categories } from '../data/events'
import { deleteDemoEvent, readDemo, saveDemoEvent } from '../data/demo'
import { api, isDemo } from '../utils/api'
import { formatEventDate, formatPrice, localDate } from '../utils/formatDate'
import { useResource } from '../utils/useResource'

const emptyEvent = { title: '', description: '', date: '', time: '', location: '', city: '', category: 'Music', price: '', capacity: '' }

export default function Organizer() {
  const { user, selectDemoRole } = useAuth()
  const canManage = ['ORGANIZER', 'ADMIN'].includes(user?.role)
  const token = user?.token
  const [revision, setRevision] = useState(0)
  const [editing, setEditing] = useState(null)
  const [removing, setRemoving] = useState(null)
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const load = useCallback((signal) => {
    if (!canManage) return []
    return isDemo ? readDemo().events.filter((event) => event.owned) : api.organizerEvents(token, signal)
  }, [canManage, token])
  const { data, error: loadError } = useResource(revision + ':' + (token || user?.role), load)

  async function save(body, id) {
    setBusy(true)
    setError('')
    try {
      if (isDemo) await saveDemoEvent(body, id)
      else {
        const { title, description, date, location, price, capacity } = body
        await api.saveEvent({ title, description, date, location, price, capacity }, token, id)
      }
      setStatus(id ? 'Event updated.' : 'Event published.')
      setEditing(null)
      setRevision((current) => current + 1)
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  async function remove() {
    setBusy(true)
    setError('')
    try {
      if (isDemo) await deleteDemoEvent(removing.id)
      else await api.deleteEvent(removing.id, token)
      setRemoving(null)
      setStatus('Event removed.')
      setRevision((current) => current + 1)
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="shell page">
      <div className="page-title organizer-title"><div><h1>Organizer workspace</h1><p>Publish events and manage ticket capacity.</p></div>
        {canManage && <button className="button button-primary" disabled={busy || !!editing || !!removing} onClick={() => { setEditing({}); setStatus(''); setError('') }}>Create event</button>}
      </div>
      {!canManage ? <div className="empty-state">
        {isDemo ? <><h2>Try the organizer workflow</h2><p>Events you publish here are saved in this browser.</p><button className="button button-primary" onClick={() => selectDemoRole('ORGANIZER')}>Enter organizer demo</button></>
          : user ? <><h2>Organizer access is required</h2><p>Your current account can browse events and book tickets.</p></>
          : <><h2>Sign in as an organizer</h2><Link className="button button-primary" to="/login" state={{ from: '/organizer' }}>Sign in</Link></>}
      </div> : <>
        {status && <p className="notice" role="status">{status}</p>}
        {error && <p className="form-error" role="alert">{error}</p>}
        {editing && <EventForm key={editing.id || 'new'} event={editing} busy={busy} onSave={save} onClose={() => { setEditing(null); setError('') }} />}
        {removing && <div className="notice remove-panel">
          <p>Remove <strong>{removing.title}</strong> from the event list?</p>
          <button className="button button-primary" disabled={busy} onClick={remove}>Remove event</button>
          <button className="button button-outline" disabled={busy} onClick={() => { setRemoving(null); setError('') }}>Keep event</button>
        </div>}
        {loadError ? <p className="notice" role="alert">{loadError}</p>
          : !data ? <p role="status">Loading your events…</p>
          : !data.length && !editing ? <div className="empty-state"><h2>No published events yet</h2><p>Create an event to add it to Explore.</p></div>
          : <div className="organizer-list">{data.map((event) => <article key={event.id} className="managed-event">
            <div><h2><Link to={'/events/' + event.id}>{event.title}</Link></h2>
              <p>{formatEventDate(event.date)} · {formatPrice(event.price)} · {event.availableSeats} / {event.capacity} seats available</p>
            </div>
            <div className="row-actions"><button className="button button-outline" disabled={busy || !!removing} onClick={() => { setEditing(event); setError(''); setStatus('') }}>Edit</button>
              <button className="button button-outline" disabled={busy || !!editing} onClick={() => { setRemoving(event); setError(''); setStatus('') }}>Remove</button>
            </div>
          </article>)}</div>}
        {isDemo && <button className="button button-outline exit-demo" disabled={busy} onClick={() => { setEditing(null); setRemoving(null); setError(''); setStatus(''); selectDemoRole('USER') }}>Exit organizer demo</button>}
      </>}
    </div>
  )
}

function EventForm({ event, busy, onSave, onClose }) {
  const [values, setValues] = useState({ ...emptyEvent, ...event })
  const update = (change) => setValues((current) => ({ ...current, [change.target.name]: change.target.value }))
  function submit(eventSubmit) {
    eventSubmit.preventDefault()
    void onSave({ ...values, title: values.title.trim(), location: values.location.trim(), price: Number(values.price), capacity: Number(values.capacity) }, event.id)
  }
  return (
    <form className="event-form" onSubmit={submit}>
      <h2>{event.id ? 'Edit event' : 'Create an event'}</h2>
      <div className="event-fields">
        <label>Event title<input name="title" value={values.title} onChange={update} maxLength="120" required /></label>
        <label>Venue<input name="location" value={values.location} onChange={update} required /></label>
        <label>Date<input type="date" name="date" value={values.date} onChange={update} min={localDate()} required /></label>
        {isDemo && <>
          <label>Time<input type="time" name="time" value={values.time} onChange={update} required /></label>
          <label>City<input name="city" value={values.city} onChange={update} required /></label>
          <label>Category<select name="category" value={values.category} onChange={update}>{categories.map((name) => <option key={name}>{name}</option>)}</select></label>
        </>}
        <label>Price in INR<input type="number" name="price" min="0" step="0.01" value={values.price} onChange={update} required /></label>
        <label>Capacity<input type="number" name="capacity" min="1" step="1" value={values.capacity} onChange={update} required /></label>
        <label className="form-wide">Description<textarea name="description" value={values.description} onChange={update} rows="4" maxLength="2000" /></label>
      </div>
      <div className="row-actions"><button className="button button-primary" disabled={busy}>{event.id ? 'Save changes' : 'Publish event'}</button><button type="button" className="button button-outline" disabled={busy} onClick={onClose}>Cancel</button></div>
    </form>
  )
}
