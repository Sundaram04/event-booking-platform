export const demoAccounts = [
  { role: 'USER', label: 'Attendee', name: 'Demo Attendee', email: 'attendee@eventline.example', password: 'EventlineAttendee!27' },
  { role: 'ORGANIZER', label: 'Organizer', name: 'Demo Organizer', email: 'organizer@eventline.example', password: 'EventlineOrganizer!27' },
  { role: 'ADMIN', label: 'Admin', name: 'Demo Admin', email: 'admin@eventline.example', password: 'EventlineAdmin!27' },
]

export const roleLabels = { USER: 'Attendee', ORGANIZER: 'Organizer', ADMIN: 'Admin' }
export const roleHome = { USER: '/events', ORGANIZER: '/organizer', ADMIN: '/admin' }

export function demoLogin(email, password) {
  const account = demoAccounts.find((entry) => entry.email === email.trim().toLowerCase() && entry.password === password)
  if (!account) throw new Error('Use one of the demo email and password pairs below.')
  return { name: account.name, email: account.email, role: account.role }
}
