import { Link, useSearchParams } from 'react-router-dom'
import { useApi } from '../api/client'
import { LoadError, Loading } from '../components/Status'
import { money, plural } from '../utils/format'

const Dashboard = () => {
  const [params, setParams] = useSearchParams()
  const query = params.get('q') ?? ''
  const { data: destinations, error, loading, reload } = useApi('/destinations')
  const { data: packages } = useApi('/packages')

  const words = query.toLowerCase().split(/\s+/).filter(Boolean)
  const matches = (destinations ?? []).filter((d) => {
    const text = `${d.name} ${d.location} ${d.country}`.toLowerCase()
    return words.every((w) => text.includes(w))
  })

  const offer = (id) => {
    const tours = (packages ?? []).filter((p) => p.destination.id === id)
    if (!tours.length) return 'No trips yet'
    return `${plural(tours.length, 'trip')} from ${money(Math.min(...tours.map((p) => p.price)))}`
  }

  return (
    <div className="page">
      <div className="page-head">
        <h1>Destinations</h1>
        <input
          type="search"
          aria-label="Search by city, region or country"
          placeholder="City, region or country"
          value={query}
          onChange={(e) => setParams(e.target.value ? { q: e.target.value } : {}, { replace: true })}
        />
      </div>

      {loading && <Loading />}
      {error && <LoadError message={error} onRetry={reload} />}

      {destinations && matches.length === 0 && (
        <div className="status">
          {query ? (
            <>
              <p>Nothing matches “{query}”.</p>
              <button type="button" className="button secondary" onClick={() => setParams({})}>Show all destinations</button>
            </>
          ) : <p>No destinations have been added yet.</p>}
        </div>
      )}

      <div className="destinations">
        {matches.map((d) => (
          <article key={d.id} className="destination">
            <Link to={`/packages/${d.id}`} className="board">
              <h2>{d.name}</h2>
              <span>{d.location}, {d.country}</span>
            </Link>
            <p>{d.description}</p>
            <p className="offer">{packages && offer(d.id)}</p>
          </article>
        ))}
      </div>
    </div>
  )
}

export default Dashboard
