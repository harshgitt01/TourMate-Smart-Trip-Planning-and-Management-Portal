import { Link } from 'react-router-dom'

const NotFound = () => (
  <div className="page">
    <h1>Page not found</h1>
    <p>The address may be mistyped or out of date.</p>
    <Link to="/dashboard" className="button">Browse destinations</Link>
  </div>
)

export default NotFound
