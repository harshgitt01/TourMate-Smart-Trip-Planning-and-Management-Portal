import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { useApi } from '../api/client'
import BookingModal from '../components/BookingModal'
import Rating from '../components/Rating'
import { LoadError, Loading } from '../components/Status'
import { getUser } from '../utils/authUtils'
import { money, plural } from '../utils/format'

const seats = (n) => {
  if (n <= 0) return 'Sold out'
  return n <= 5 ? `Only ${plural(n, 'seat')} left` : `${n} seats left`
}

const TourPackages = () => {
  const { destinationId } = useParams()
  const navigate = useNavigate()
  const location = useLocation()
  const destination = useApi(`/destinations/${destinationId}`)
  const tours = useApi(`/packages/destination/${destinationId}`)
  const { data: ratings } = useApi('/reviews/summary')
  const [selected, setSelected] = useState(null)
  const [sort, setSort] = useState('')
  const [max, setMax] = useState('')

  if (destination.loading || tours.loading) return <Loading />
  const error = destination.error || tours.error
  if (error) {
    return <LoadError message={error} onRetry={() => { destination.reload(); tours.reload() }} />
  }

  const shown = tours.data
    .filter((t) => !max || t.price <= Number(max))
    .sort((a, b) => (sort === 'low' ? a.price - b.price : sort === 'high' ? b.price - a.price : a.id - b.id))

  const book = (tour) => {
    if (getUser()) setSelected(tour)
    else navigate('/login', { state: { from: location.pathname } })
  }

  const { name, location: region, country, description } = destination.data

  return (
    <div className="page">
      <Link to="/dashboard">All destinations</Link>
      <div className="destination-head">
        <div className="board">
          <h1>{name}</h1>
          <span>{region}, {country}</span>
        </div>
        <p>{description}</p>
      </div>

      {tours.data.length === 0 && <p className="status">No trips to {name} are on sale yet.</p>}

      {tours.data.length > 1 && (
        <div className="filters">
          <label>
            Sort by
            <select value={sort} onChange={(e) => setSort(e.target.value)}>
              <option value="">Newest last</option>
              <option value="low">Price, low to high</option>
              <option value="high">Price, high to low</option>
            </select>
          </label>
          <label>
            Highest price (₹)
            <input type="number" min="0" inputMode="numeric" value={max} onChange={(e) => setMax(e.target.value)} />
          </label>
        </div>
      )}

      {tours.data.length > 0 && shown.length === 0 && (
        <div className="status">
          <p>No trips cost {money(max)} or less.</p>
          <button type="button" className="button secondary" onClick={() => setMax('')}>Clear price limit</button>
        </div>
      )}

      <div className="tours">
        {shown.map((t) => {
          const rating = ratings?.find((r) => r.packageId === t.id)
          return (
            <article key={t.id} className="tour">
              <div>
                <h2>{t.packageName}</h2>
                {rating && <Rating value={rating.average} reviews={rating.reviews} />}
                {t.description && <p>{t.description}</p>}
              </div>
              <div className="tour-buy">
                <p className="price">{money(t.price)}</p>
                <p>per person, {t.duration}</p>
                <p className={t.availableSlots <= 5 ? 'few' : undefined}>{seats(t.availableSlots)}</p>
                <button type="button" className="button" disabled={t.availableSlots <= 0} onClick={() => book(t)}>
                  Book this trip
                </button>
              </div>
            </article>
          )
        })}
      </div>

      {selected && <BookingModal tour={selected} onClose={() => setSelected(null)} onSeatsChanged={tours.reload} />}
    </div>
  )
}

export default TourPackages
