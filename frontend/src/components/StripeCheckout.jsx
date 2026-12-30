import { useState } from 'react'
import { loadStripe } from '@stripe/stripe-js'
import { Elements, PaymentElement, useElements, useStripe } from '@stripe/react-stripe-js'

const key = import.meta.env.VITE_STRIPE_PUBLISHABLE_KEY
const stripePromise = key ? loadStripe(key) : null

const PaymentForm = ({ bookingId, label, onPaid }) => {
  const stripe = useStripe()
  const elements = useElements()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const pay = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    const result = await stripe.confirmPayment({
      elements,
      // Some methods leave the site to finish. My trips confirms the booking on the way back.
      confirmParams: { return_url: `${window.location.origin}/my-bookings?booking=${bookingId}` },
      redirect: 'if_required',
    })
    if (result.error) {
      setError(result.error.message)
    } else if (result.paymentIntent.status === 'succeeded') {
      await onPaid()
    } else {
      setError('Your bank is still processing this payment. Check My trips in a few minutes.')
    }
    setBusy(false)
  }

  return (
    <form onSubmit={pay}>
      <PaymentElement />
      {error && <p className="form-error" role="alert">{error}</p>}
      <button className="button wide" disabled={busy || !stripe}>{busy ? 'Paying…' : label}</button>
    </form>
  )
}

const StripeCheckout = ({ clientSecret, ...props }) =>
  stripePromise ? (
    <Elements stripe={stripePromise} options={{ clientSecret }}>
      <PaymentForm {...props} />
    </Elements>
  ) : (
    <p className="form-error" role="alert">Card payments aren't set up: VITE_STRIPE_PUBLISHABLE_KEY is missing.</p>
  )

export default StripeCheckout
