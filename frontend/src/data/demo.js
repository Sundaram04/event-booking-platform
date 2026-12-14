import { createSampleEvents } from './events.js'
import { localDate } from '../utils/formatDate.js'

const storageKey = 'eventline-demo-v1'

export function readDemo() {
  const stored = localStorage.getItem(storageKey)
  if (stored) {
    try {
      const data = JSON.parse(stored)
      if (Array.isArray(data.events) && Array.isArray(data.tickets)) return data
    } catch {
      // Seed again if this browser has unusable demo data.
    }
  }
  const data = { events: createSampleEvents(), tickets: [] }
  writeDemo(data)
  return data
}

function writeDemo(data) {
  localStorage.setItem(storageKey, JSON.stringify(data))
}

export function reserveDemo(data, eventId, seats, bookingId, now = new Date()) {
  const existing = data.tickets.find((ticket) => ticket.id === bookingId)
  if (existing) {
    if (existing.eventId !== eventId || existing.seatsBooked !== seats) {
      throw new Error('This reservation reference is already in use.')
    }
    return { data, ticket: existing }
  }
  const event = data.events.find((item) => item.id === eventId)
  if (!event || event.published === false) throw new Error('This event is not available for booking.')
  if (event.date < localDate(now)) throw new Error('This event has already taken place.')
  if (!Number.isInteger(seats) || seats < 1 || seats > event.availableSeats) {
    throw new Error('Only ' + event.availableSeats + ' seats are available.')
  }
  const ticket = {
    id: bookingId, eventId, eventTitle: event.title, seatsBooked: seats, bookedAt: now.toISOString(),
    status: 'CONFIRMED', total: event.price * seats,
  }
  return {
    ticket,
    data: {
      events: data.events.map((item) => item.id === eventId ? { ...item, availableSeats: item.availableSeats - seats } : item),
      tickets: [ticket, ...data.tickets],
    },
  }
}

function runInBrowserLock(action) {
  return navigator.locks ? navigator.locks.request(storageKey, action) : Promise.resolve().then(action)
}

export function bookDemo(eventId, seats, key) {
  return runInBrowserLock(() => {
    const { data, ticket } = reserveDemo(readDemo(), eventId, seats, key)
    writeDemo(data)
    return ticket
  })
}

export function saveDemoEvent(body, id) {
  return runInBrowserLock(() => {
    const data = readDemo()
    const current = data.events.find((item) => item.id === id)
    if (id && !current?.owned) throw new Error('This event cannot be edited in the demo.')
    if (body.date < localDate() || !Number.isInteger(body.capacity) || body.capacity < 1 ||
        !Number.isFinite(body.price) || body.price < 0 || !body.title.trim() || !body.location.trim()) {
      throw new Error('Enter a valid event, date, price and capacity.')
    }
    const booked = current ? current.capacity - current.availableSeats : 0
    if (body.capacity < booked) throw new Error('Capacity cannot be lower than the number of seats booked.')
    const event = {
      ...body, id: id || crypto.randomUUID(), owned: true, availableSeats: body.capacity - booked,
      published: current?.published !== false, moderationReason: current?.moderationReason, moderatedBy: current?.moderatedBy,
    }
    const events = current ? data.events.map((item) => item.id === id ? event : item) : [...data.events, event]
    writeDemo({ ...data, events })
    return event
  })
}

export function deleteDemoEvent(id) {
  return runInBrowserLock(() => {
    const data = readDemo()
    const current = data.events.find((item) => item.id === id)
    if (!current?.owned) throw new Error('This event cannot be removed in the demo.')
    if (data.tickets.some((ticket) => ticket.eventId === id)) throw new Error('This event has tickets attached.')
    writeDemo({ ...data, events: data.events.filter((item) => item.id !== id) })
  })
}

export function moderateDemoEvent(id, published, reason, user) {
  return runInBrowserLock(() => {
    if (user?.role !== 'ADMIN') throw new Error('Admin access is required.')
    const note = reason.trim()
    if (!note || note.length > 400) throw new Error('Enter a reason of at most 400 characters.')
    const data = readDemo()
    const event = data.events.find((item) => item.id === id)
    if (!event) throw new Error('This event could not be found.')
    if ((event.published !== false) === published) throw new Error('This event already has that visibility.')
    const updated = { ...event, published, moderationReason: note, moderatedBy: user.email }
    writeDemo({ ...data, events: data.events.map((item) => item.id === id ? updated : item) })
    return updated
  })
}
