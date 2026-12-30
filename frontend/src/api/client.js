import axios from 'axios'
import { useCallback, useEffect, useState } from 'react'
import { getUser, getToken, logOut } from '../utils/authUtils'

// Everything goes through the API gateway. Vite (dev) and nginx (Docker) proxy /api to it.
export const api = axios.create({ baseURL: `${import.meta.env.VITE_API_URL ?? ''}/api` })

api.interceptors.request.use((config) => {
  if (getUser()) config.headers.Authorization = `Bearer ${getToken()}`
  return config
})

api.interceptors.response.use(undefined, (error) => {
  // A rejected session, as opposed to a wrong password on the login form.
  if (error.response?.status === 401 && !error.config.url.startsWith('/auth/')) {
    logOut()
    window.location.assign('/login?expired=1')
  }
  return Promise.reject(error)
})

export const errorMessage = (error) =>
  error.response?.data?.message ??
  "TourMate's server can't be reached. Check your connection and try again."

/** Loads a GET endpoint. `reload` fetches it again and keeps the old data on screen meanwhile. */
export const useApi = (path) => {
  const [state, setState] = useState({ path: null, data: null, error: '' })
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let current = true
    api.get(path).then(
      ({ data }) => current && setState({ path, data, error: '' }),
      (e) => current && setState({ path, data: null, error: errorMessage(e) }),
    )
    return () => { current = false }
  }, [path, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])
  const loading = state.path !== path
  return { data: loading ? null : state.data, error: loading ? '' : state.error, loading, reload }
}
