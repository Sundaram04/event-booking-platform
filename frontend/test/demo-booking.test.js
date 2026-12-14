import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createSampleEvents } from '../src/data/events.js'
import { reserveDemo } from '../src/data/demo.js'

const now = new Date(2027, 0, 4, 12)
const fixture = () => ({ events: createSampleEvents(now), tickets: [] })

test('reservation creates a ticket and subtracts exactly the reserved seats', () => {
  const initial = fixture()
  const result = reserveDemo(initial, '1', 2, 'ref-1', now)
  assert.equal(result.ticket.seatsBooked, 2)
  assert.equal(result.ticket.status, 'CONFIRMED')
  assert.equal(result.ticket.eventTitle, initial.events[0].title)
  assert.equal(result.data.events[0].availableSeats, initial.events[0].availableSeats - 2)
  assert.equal(initial.tickets.length, 0)
})

test('the same retry returns the original ticket without decrementing seats again', () => {
  const first = reserveDemo(fixture(), '1', 2, 'ref-1', now)
  const repeat = reserveDemo(first.data, '1', 2, 'ref-1', now)
  assert.equal(repeat.data, first.data)
  assert.deepEqual(repeat.ticket, first.ticket)
  assert.throws(() => reserveDemo(first.data, '1', 1, 'ref-1', now), /already in use/)
})

test('sold-out or oversized orders leave inventory unchanged', () => {
  const initial = fixture()
  assert.throws(() => reserveDemo(initial, '6', 1, 'ref-1', now), /0 seats/)
  assert.throws(() => reserveDemo(initial, '1', 500, 'ref-2', now), /42 seats/)
  assert.equal(initial.events[0].availableSeats, 42)
  assert.equal(initial.tickets.length, 0)
})

test('past events and invalid quantities are rejected', () => {
  const initial = fixture()
  assert.throws(() => reserveDemo(initial, '1', 1, 'ref-1', new Date(2028, 0, 1)), /already taken place/)
  assert.throws(() => reserveDemo(initial, '1', 1.5, 'ref-2', now), /42 seats/)
})
