import { lazy, Suspense, useEffect, useState } from 'react'
import { api, errorMessage } from '../api/client'
import { money, plural } from '../utils/format'
import { Loading } from './Status'

const StripeCheckout = lazy(() => import('./StripeCheckout'))

/** Pays for a pending booking. Used right after booking and from My trips. */
const Checkout = ({ booking, onPaid }) => {
  const [session, setSession] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const url = `/payments/booking/${booking.id}`

  useEffect(() => {
    let current = true
    api.post(`${url}/start`).then(
      ({ data }) => current && setSession(data),
      (e) => current && setError(errorMessage(e)),
    )
    return () => { current = false }
  }, [url])

  const confirm = async () => {
    setBusy(true)
    setError('')
    try {
      const { data } = await api.post(`${url}/confirm`)
      onPaid(data)
    } catch (e) {
      setError(errorMessage(e))
      setBusy(false)
    }
  }

  const label = `Pay ${money(booking.totalAmount)}`

  return (
    <>
      <dl className="facts">
        <div><dt>Trip</dt><dd>{booking.packageName}</dd></div>
        <div><dt>Travellers</dt><dd>{plural(booking.travellers, 'person', 'people')}</dd></div>
        <div><dt>Total</dt><dd>{money(booking.totalAmount)}</dd></div>
      </dl>
      {error && <p className="form-error" role="alert">{error}</p>}
      {!session && !error && <Loading />}
      {session?.mode === 'demo' && (
        <>
          <p className="notice">This site is in demo mode. No money is taken and no card is needed.</p>
          <button type="button" className="button wide" onClick={confirm} disabled={busy}>
            {busy ? 'Paying…' : label}
          </button>
        </>
      )}
      {session?.mode === 'stripe' && (
        <Suspense fallback={<Loading />}>
          <StripeCheckout clientSecret={session.clientSecret} bookingId={booking.id} label={label} onPaid={confirm} />
        </Suspense>
      )}
    </>
  )
}

export default Checkout
