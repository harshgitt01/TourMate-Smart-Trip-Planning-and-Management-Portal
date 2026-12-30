import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'
import { api, errorMessage } from '../api/client'
import { money, tomorrow } from '../utils/format'
import Checkout from './Checkout'
import Modal from './Modal'

const BookingModal = ({ tour, onClose, onSeatsChanged }) => {
  const navigate = useNavigate()
  const [booking, setBooking] = useState(null)
  const [travellers, setTravellers] = useState(1)
  const [travelDate, setTravelDate] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const maxTravellers = Math.min(10, tour.availableSlots)

  const hold = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      const { data } = await api.post('/bookings', { packageId: tour.id, travelDate, travellers })
      setBooking(data)
    } catch (err) {
      setError(errorMessage(err))
      setBusy(false)
    }
    onSeatsChanged()
  }

  const paid = () => {
    toast.success('Booking confirmed')
    navigate('/my-bookings')
  }

  const close = () => {
    if (booking) toast('Your seats are held for now. Pay from My trips to keep them.')
    onClose()
  }

  if (booking) {
    return (
      <Modal title="Pay for your trip" onClose={close}>
        <Checkout booking={booking} onPaid={paid} />
      </Modal>
    )
  }

  return (
    <Modal title={tour.packageName} onClose={close}>
      <form onSubmit={hold}>
        <label>
          Travel date
          <input type="date" required min={tomorrow()} value={travelDate} onChange={(e) => setTravelDate(e.target.value)} />
        </label>
        <label>
          Travellers
          <select value={travellers} onChange={(e) => setTravellers(Number(e.target.value))}>
            {Array.from({ length: maxTravellers }, (_, i) => <option key={i} value={i + 1}>{i + 1}</option>)}
          </select>
        </label>
        <p className="total">
          <span>{money(tour.price)} × {travellers}</span>
          <strong>{money(tour.price * travellers)}</strong>
        </p>
        {error && <p className="form-error" role="alert">{error}</p>}
        <button className="button wide" disabled={busy}>{busy ? 'Holding seats…' : 'Continue to payment'}</button>
      </form>
    </Modal>
  )
}

export default BookingModal
