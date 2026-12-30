import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import toast from 'react-hot-toast'
import { api, errorMessage, useApi } from '../api/client'
import Checkout from '../components/Checkout'
import ConfirmModal from '../components/ConfirmModal'
import Modal from '../components/Modal'
import { LoadError, Loading } from '../components/Status'
import { getUser } from '../utils/authUtils'
import { date, money, tomorrow } from '../utils/format'

const STATUS = {
  PENDING: 'Waiting for payment',
  CONFIRMED: 'Confirmed',
  CANCELLED: 'Cancelled',
  EXPIRED: 'Expired unpaid',
}

const downloadTicket = async (element, id) => {
  const toastId = toast.loading('Preparing your ticket…')
  try {
    const [{ default: html2canvas }, { default: JsPDF }] = await Promise.all([import('html2canvas'), import('jspdf')])
    const canvas = await html2canvas(element, { scale: 2, backgroundColor: '#ffffff' })
    const pdf = new JsPDF('p', 'mm', 'a4')
    const width = pdf.internal.pageSize.getWidth() - 20
    pdf.addImage(canvas.toDataURL('image/png'), 'PNG', 10, 10, width, (canvas.height * width) / canvas.width)
    pdf.save(`TourMate-ticket-${id}.pdf`)
    toast.success('Ticket downloaded', { id: toastId })
  } catch (e) {
    console.error(e)
    toast.error("The ticket couldn't be created. Try again.", { id: toastId })
  }
}

const Ticket = ({ booking: b, onPay, onCancel }) => {
  const ref = useRef(null)
  const open = b.status === 'PENDING' || b.status === 'CONFIRMED'
  const beforeTravel = !b.travelDate || b.travelDate >= tomorrow()

  return (
    <li>
      <article ref={ref} className={`ticket ${b.status.toLowerCase()}`}>
        <div className="ticket-main">
          <h2>{b.packageName ?? `Trip ${b.packageId}`}</h2>
          {b.destinationName && <p>{b.destinationName}, {b.duration}</p>}
          <dl className="facts">
            <div><dt>Traveller</dt><dd>{b.travellerName ?? getUser()?.name}</dd></div>
            <div><dt>Travel date</dt><dd>{b.travelDate ? date(b.travelDate) : 'Not set'}</dd></div>
            <div><dt>Seats</dt><dd>{b.travellers ?? 1}</dd></div>
          </dl>
        </div>
        <div className="ticket-stub">
          <p>Booking {b.id}</p>
          {b.totalAmount != null && <p className="price">{money(b.totalAmount)}</p>}
          <p className="ticket-status">{STATUS[b.status]}</p>
        </div>
      </article>
      {open && (
        <div className="actions">
          {b.status === 'PENDING' && b.totalAmount != null && (
            <button type="button" className="button" onClick={() => onPay(b)}>Pay now</button>
          )}
          {b.status === 'CONFIRMED' && (
            <button type="button" className="button secondary" onClick={() => downloadTicket(ref.current, b.id)}>
              Download ticket
            </button>
          )}
          {beforeTravel && <button type="button" className="link" onClick={() => onCancel(b)}>Cancel booking</button>}
        </div>
      )}
    </li>
  )
}

const MyBookings = () => {
  const { data: bookings, error, loading, reload } = useApi('/bookings/me')
  const [params, setParams] = useSearchParams()
  const [paying, setPaying] = useState(null)
  const [cancelling, setCancelling] = useState(null)
  const returned = params.get('redirect_status') && params.get('booking')

  // Back from a bank page: ask the server to check the payment.
  useEffect(() => {
    if (!returned) return
    api.post(`/payments/booking/${returned}/confirm`)
      .then(() => toast.success('Booking confirmed'), (e) => toast.error(errorMessage(e)))
      .finally(() => {
        setParams({}, { replace: true })
        reload()
      })
  }, [returned, setParams, reload])

  const cancel = async () => {
    await api.put(`/bookings/${cancelling.id}/cancel`)
    toast.success('Booking cancelled')
    reload()
  }

  return (
    <div className="page narrow">
      <h1>My trips</h1>
      {loading && <Loading />}
      {error && <LoadError message={error} onRetry={reload} />}
      {bookings?.length === 0 && (
        <div className="status">
          <p>You haven't booked a trip yet.</p>
          <Link to="/dashboard" className="button">Find a trip</Link>
        </div>
      )}
      <ul className="tickets">
        {bookings?.map((b) => <Ticket key={b.id} booking={b} onPay={setPaying} onCancel={setCancelling} />)}
      </ul>

      {paying && (
        <Modal title="Pay for your trip" onClose={() => setPaying(null)}>
          <Checkout
            booking={paying}
            onPaid={() => {
              toast.success('Booking confirmed')
              setPaying(null)
              reload()
            }}
          />
        </Modal>
      )}
      {cancelling && (
        <ConfirmModal title="Cancel this booking?" action="Cancel booking" onConfirm={cancel} onClose={() => setCancelling(null)}>
          {cancelling.status === 'CONFIRMED' && cancelling.totalAmount != null
            ? `Your seats will be released and ${money(cancelling.totalAmount)} will be refunded to the way you paid.`
            : 'Your seats will be released.'}
        </ConfirmModal>
      )}
    </div>
  )
}

export default MyBookings
