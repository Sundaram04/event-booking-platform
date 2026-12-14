import assert from 'node:assert/strict'
import { test } from 'node:test'
import { demoAccounts, demoLogin } from '../src/data/demoAccounts.js'
import { moderateDemoEvent, readDemo, reserveDemo } from '../src/data/demo.js'

test('each demo login resolves its assigned role without retaining a password', () => {
  for (const entry of demoAccounts) {
    assert.deepEqual(demoLogin(entry.email, entry.password), { name: entry.name, email: entry.email, role: entry.role })
  }
  assert.throws(() => demoLogin(demoAccounts[0].email, demoAccounts[2].password), /demo email and password/)
})

test('only the admin can hide a listing, and hidden events cannot be booked', async () => {
  const store = new Map()
  const navigatorDescriptor = Object.getOwnPropertyDescriptor(globalThis, 'navigator')
  Object.defineProperty(globalThis, 'navigator', { configurable: true, value: {} })
  globalThis.localStorage = { getItem: (key) => store.get(key), setItem: (key, value) => store.set(key, value) }
  try {
    const { events } = readDemo()
    await assert.rejects(moderateDemoEvent(events[0].id, false, 'Catalog review', { role: 'ORGANIZER' }), /Admin access/)
    await moderateDemoEvent(events[0].id, false, 'Catalog review', { role: 'ADMIN', email: 'admin@eventline.example' })
    const moderated = readDemo()
    assert.equal(moderated.events[0].published, false)
    assert.equal(moderated.events[0].moderationReason, 'Catalog review')
    assert.throws(() => reserveDemo(moderated, events[0].id, 1, 'test-booking'), /not available/)
    await moderateDemoEvent(events[0].id, true, 'Ready to list', { role: 'ADMIN', email: 'admin@eventline.example' })
    assert.equal(readDemo().events[0].published, true)
  } finally {
    delete globalThis.localStorage
    if (navigatorDescriptor) Object.defineProperty(globalThis, 'navigator', navigatorDescriptor)
    else delete globalThis.navigator
  }
})
