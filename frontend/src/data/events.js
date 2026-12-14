import { localDate } from '../utils/formatDate.js'

export const categories = ['Music', 'Technology', 'Arts', 'Business', 'Design']
export const eventPhotos = {
  Music: 'music.jpg',
  Technology: 'technology.jpg',
  Arts: 'arts.jpg',
  Business: 'business.jpg',
  Design: 'design.jpg',
}

const samples = [
  ['Echoes Music Festival', 'Music', 'Three stages, twelve acts and an evening of indie, electronic and fusion music under the open sky.', 'Jayamahal Palace Grounds', 'Bengaluru', 1499, 320, 42, '17:00', 22],
  ['TechConnect Summit', 'Technology', 'An afternoon of practical talks from engineers and founders building the next generation of software.', 'Chennai Trade Centre', 'Chennai', 999, 240, 84, '09:30', 29],
  ['Indie Art & Craft Fair', 'Arts', 'Meet independent artists and shop ceramics, prints and handmade objects at a weekend market.', 'Phoenix MarketCity Grounds', 'Chennai', 0, 450, 161, '11:00', 36],
  ['Startup Founders Meetup', 'Business', 'Swap notes with local founders over a relaxed evening of short talks and introductions.', 'The Hive Coworking', 'Chennai', 0, 60, 12, '18:30', 15],
  ['UI/UX Design Workshop', 'Design', 'Build a prototype from scratch in a hands-on session covering interaction design and accessibility.', 'Design Loft Studio', 'Bengaluru', 899, 40, 18, '10:00', 42],
  ['DevConf India', 'Technology', 'A community-run developer conference covering backend systems, cloud infrastructure and open source.', 'HITEX Exhibition Centre', 'Hyderabad', 1999, 500, 0, '09:00', 49],
  ['Sunset Jazz Evening', 'Music', 'A small ensemble reimagines classic standards with an intimate rooftop set as the sun goes down.', 'The Marina Rooftop', 'Chennai', 1299, 70, 4, '18:00', 24],
  ['Frames Photography Workshop', 'Arts', 'A guided photography walk with practical exercises in composition, light and street photography.', 'Fort Kochi Arts Gallery', 'Kochi', 699, 25, 9, '16:00', 56],
  ['Business Leaders Networking Night', 'Business', 'An evening of structured introductions and conversations over dinner with founders and operators.', 'Taj Lands End', 'Mumbai', 1799, 80, 22, '19:00', 63],
]

export function createSampleEvents(now = new Date()) {
  return samples.map(([title, category, description, location, city, price, capacity, availableSeats, time, days], index) => {
    const date = new Date(now)
    date.setDate(date.getDate() + days)
    return { id: String(index + 1), title, category, description, date: localDate(date), time, location, city, price, capacity, availableSeats }
  })
}

export function eventPhoto(event) {
  return import.meta.env.BASE_URL + 'images/' + (eventPhotos[event.category] || 'business.jpg')
}
