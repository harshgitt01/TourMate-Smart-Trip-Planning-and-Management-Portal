import { Suspense, useEffect } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'
import { getUser, logOut } from '../utils/authUtils'
import { Loading } from './Status'

const Layout = () => {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const user = getUser()

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  const handleLogout = () => {
    logOut()
    navigate('/')
  }

  return (
    <>
      <a className="skip-link" href="#main">Skip to content</a>
      <header className="site-header">
        <Link to="/" className="brand">TourMate</Link>
        <nav aria-label="Main">
          <NavLink to="/dashboard">Destinations</NavLink>
          <NavLink to="/my-reviews">Reviews</NavLink>
          {user && <NavLink to="/my-bookings">My trips</NavLink>}
          {user?.isAdmin && <NavLink to="/admin">Admin</NavLink>}
          {user
            ? <button type="button" className="link" onClick={handleLogout}>Log out</button>
            : <NavLink to="/login">Log in</NavLink>}
        </nav>
      </header>
      <main id="main">
        <Suspense fallback={<Loading />}>
          <Outlet />
        </Suspense>
      </main>
      <footer className="site-footer">
        <p>© {new Date().getFullYear()} TourMate</p>
        <p>Created by Adarsh Mani and Abhishek Kushwaha</p>
      </footer>
      <Toaster position="bottom-center" toastOptions={{ className: 'toast' }} />
    </>
  )
}

export default Layout
