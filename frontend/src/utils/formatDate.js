const priceFormat = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 })

export function formatPrice(price) {
  return price === 0 ? 'Free' : priceFormat.format(price)
}

export function formatEventDate(value, options = { day: 'numeric', month: 'short', year: 'numeric' }) {
  if (!value) return ''
  const date = new Date(value.slice(0, 10) + 'T00:00:00')
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('en-IN', options)
}

export function localDate(value = new Date()) {
  const month = String(value.getMonth() + 1).padStart(2, '0')
  const day = String(value.getDate()).padStart(2, '0')
  return value.getFullYear() + '-' + month + '-' + day
}

export function formatTime(time) {
  if (!time) return ''
  return new Date('2000-01-01T' + time).toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit' })
}
