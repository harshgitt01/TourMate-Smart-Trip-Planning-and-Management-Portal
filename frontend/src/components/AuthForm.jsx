import { useState } from 'react'
import { errorMessage } from '../api/client'

/** The shared shell for log in, sign up and password reset. `onSubmit` gets the form's values. */
const AuthForm = ({ title, notice, action, onSubmit, footer, children }) => {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      await onSubmit(Object.fromEntries(new FormData(e.target)))
    } catch (err) {
      setError(err.isAxiosError ? errorMessage(err) : err.message)
    }
    setBusy(false)
  }

  return (
    <div className="page form-page">
      <h1>{title}</h1>
      {notice && <p className="notice">{notice}</p>}
      <form onSubmit={submit}>
        {children}
        {error && <p className="form-error" role="alert">{error}</p>}
        <button className="button wide" disabled={busy}>{busy ? 'One moment…' : action}</button>
      </form>
      <p>{footer}</p>
    </div>
  )
}

export default AuthForm
