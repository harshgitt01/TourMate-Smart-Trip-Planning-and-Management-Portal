const KEY = 'token'

export const getToken = () => localStorage.getItem(KEY)
export const logIn = (token) => localStorage.setItem(KEY, token)
export const logOut = () => localStorage.removeItem(KEY)

/**
 * The signed-in user, or null if there is no token or it has expired.
 * This only decides what to show. The server checks every request itself.
 */
export const getUser = () => {
  try {
    const base64 = getToken().split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const bytes = Uint8Array.from(atob(base64), (c) => c.charCodeAt(0))
    const claims = JSON.parse(new TextDecoder().decode(bytes))
    if (claims.exp * 1000 <= Date.now()) return null
    return { id: claims.id, email: claims.sub, name: claims.name || claims.sub, isAdmin: claims.role === 'ADMIN' }
  } catch {
    return null
  }
}
