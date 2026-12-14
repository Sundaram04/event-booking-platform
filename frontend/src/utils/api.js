export const isDemo = import.meta.env.MODE === 'pages' || import.meta.env.VITE_DEMO === 'true'
const baseUrl = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '')

async function request(path, { token, body, headers, ...options } = {}) {
  let response
  try {
    response = await fetch(baseUrl + '/api/v1' + path, {
      ...options,
      headers: {
        Accept: 'application/json',
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
        ...(token && { Authorization: 'Bearer ' + token }),
        ...headers,
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new Error('Could not reach the booking service. Please try again.')
  }
  const data = await response.json().catch(() => null)
  if (!response.ok) {
    const error = new Error(data?.message || data?.detail || {
      401: 'Sign in again to continue.',
      403: 'You do not have permission for this action.',
      404: 'This item could not be found.',
      503: 'The booking service is temporarily unavailable.',
    }[response.status] || 'Request failed (' + response.status + ').')
    error.status = response.status
    throw error
  }
  return data
}

const catalogPath = (page) => '/events?page=' + page + '&size=50&sortBy=date'

export const api = {
  login: (body) => request('/auth/login', { method: 'POST', body }),
  register: (body) => request('/auth/register', { method: 'POST', body }),
  googleConfig: (signal) => request('/auth/google', { signal }),
  googleLogin: (body) => request('/auth/google', { method: 'POST', body }),
  adminEvents: (token, signal) => request('/admin/events', { token, signal }),
  moderateEvent: (id, body, token) => request('/admin/events/' + id + '/visibility', { method: 'PUT', body, token }),
  async listEvents(signal) {
    const first = await request(catalogPath(0), { signal })
    const items = [...first.content]
    for (let page = 1; page < first.totalPages; page += 1) {
      const next = await request(catalogPath(page), { signal })
      items.push(...next.content)
    }
    return items
  },
  event: (id, signal) => request('/events/' + id, { signal }),
  tickets: (token, signal) => request('/bookings', { token, signal }),
  book: (id, seats, key, token) => request('/bookings/' + id, {
    method: 'POST',
    token,
    body: { seats },
    headers: { 'Idempotency-Key': key },
  }),
  organizerEvents: (token, signal) => request('/events/organizer', { token, signal }),
  saveEvent: (body, token, id) => request(id ? '/events/' + id : '/events', {
    method: id ? 'PUT' : 'POST', body, token,
  }),
  deleteEvent: (id, token) => request('/events/' + id, { method: 'DELETE', token }),
}
