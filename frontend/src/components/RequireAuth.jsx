import { Navigate, useLocation } from 'react-router-dom'
import { getUser } from '../utils/authUtils'

const RequireAuth = ({ admin = false, children }) => {
  const location = useLocation()
  const user = getUser()
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  }
  if (admin && !user.isAdmin) {
    return (
      <div className="page">
        <h1>Admins only</h1>
        <p>Your account can't manage the catalog. Log in with an admin account to continue.</p>
      </div>
    )
  }
  return children
}

export default RequireAuth
