import { useCallback, useState } from 'react'
import { useAuth } from '../contexts/AuthContext'
import { moderateDemoEvent, readDemo } from '../data/demo'
import { api, isDemo } from '../utils/api'
import { useResource } from '../utils/useResource'
import { formatEventDate } from '../utils/formatDate'

export default function Admin() {
  const { user } = useAuth()
  const token = user.token
  const [revision, setRevision] = useState(0)
  const [target, setTarget] = useState(null)
  const [reason, setReason] = useState('')
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const load = useCallback((signal) => isDemo ? readDemo().events : api.adminEvents(token, signal), [token])
  const { data, error: loadError } = useResource('moderation:' + revision, load)

  async function submit(event) {
    event.preventDefault()
    const publish = target.published === false
    setBusy(true)
    setError('')
    try {
      if (isDemo) await moderateDemoEvent(target.id, publish, reason, user)
      else await api.moderateEvent(target.id, { published: publish, reason }, token)
      setNotice(publish ? 'Event published.' : 'Event unpublished.')
      setTarget(null)
      setRevision((current) => current + 1)
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  return <div className="shell page">
    <div className="page-title"><h1>Admin workspace</h1><p>Review event listings from all organizers and manage their public visibility.</p></div>
    {notice && <p className="notice" role="status">{notice}</p>}
    {loadError && <p className="form-error" role="alert">{loadError}</p>}
    {target && <form className="event-form moderation-form" onSubmit={submit}>
      <h2>{target.published === false ? 'Publish ' : 'Unpublish '}{target.title}</h2>
      <label>Reason<textarea value={reason} onChange={(event) => setReason(event.target.value)} required maxLength="400" rows="3" /></label>
      {error && <p className="form-error" role="alert">{error}</p>}
      <div className="row-actions">
        <button className="button button-primary" disabled={busy}>{target.published === false ? 'Confirm publish' : 'Confirm unpublish'}</button>
        <button type="button" className="button button-outline" disabled={busy} onClick={() => setTarget(null)}>Cancel</button>
      </div>
    </form>}
    {!data && !loadError && <p role="status">Loading event listings…</p>}
    {data && !data.length && <div className="empty-state"><h2>No event listings yet</h2></div>}
    {data && <div className="organizer-list">{data.map((event) => (
      <article key={event.id} className="managed-event">
        <div>
          <span className="category-tag">{event.published === false ? 'Unpublished' : 'Published'}</span>
          <h2>{event.title}</h2>
          <p>{formatEventDate(event.date)} · {event.organizerEmail || (event.owned ? 'Demo Organizer' : 'Sample catalog')}</p>
          {event.moderationReason && <p>Latest reason: {event.moderationReason}</p>}
        </div>
        <button className="button button-outline" disabled={busy || !!target} onClick={() => { setTarget(event); setReason(''); setNotice(''); setError('') }}>{event.published === false ? 'Publish' : 'Unpublish'}</button>
      </article>
    ))}</div>}
  </div>
}
