import { Link, useNavigate } from 'react-router-dom'
import { useApi } from '../api/client'
import Rating from '../components/Rating'
import { money } from '../utils/format'

const LandingPage = () => {
  const navigate = useNavigate()
  const { data: packages } = useApi('/packages')
  const { data: reviews } = useApi('/reviews')

  const search = (e) => {
    e.preventDefault()
    const q = new FormData(e.target).get('q').trim()
    navigate(q ? `/dashboard?q=${encodeURIComponent(q)}` : '/dashboard')
  }

  const open = (packages ?? []).filter((p) => p.availableSlots > 0).slice(0, 6)
  const recent = (reviews ?? []).slice(0, 3)

  return (
    <>
      <section className="hero">
        <div className="station">
          <div className="board hero-board">
            <h1>Where to next?</h1>
            <form onSubmit={search} role="search">
              <input name="q" type="search" aria-label="City, region or country" placeholder="City, region or country" />
              <button className="button ink">Find trips</button>
            </form>
          </div>
        </div>
      </section>

      {open.length > 0 && (
        <section className="page">
          <div className="page-head">
            <h2>Open for booking</h2>
            <Link to="/dashboard">See all destinations</Link>
          </div>
          <ul className="departures">
            {open.map((p) => (
              <li key={p.id}>
                <Link to={`/packages/${p.destination.id}`}>
                  <span className="place">{p.destination.name}</span>
                  <span className="trip">{p.packageName}</span>
                  <span>{p.duration}</span>
                  <span>{p.availableSlots} seats</span>
                  <span className="price">{money(p.price)}</span>
                </Link>
              </li>
            ))}
          </ul>
        </section>
      )}

      {recent.length > 0 && (
        <section className="page">
          <div className="page-head">
            <h2>From recent travellers</h2>
            <Link to="/my-reviews">Read all reviews</Link>
          </div>
          <div className="quotes">
            {recent.map((r) => (
              <figure key={r.id}>
                <Rating value={r.rating} />
                <blockquote>{r.comment}</blockquote>
                <figcaption>{r.authorName ?? 'A traveller'}</figcaption>
              </figure>
            ))}
          </div>
        </section>
      )}
    </>
  )
}

export default LandingPage
