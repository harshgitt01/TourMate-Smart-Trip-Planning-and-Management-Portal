import { useState } from 'react'
import toast from 'react-hot-toast'
import { api, errorMessage, useApi } from '../api/client'
import ConfirmModal from '../components/ConfirmModal'
import Modal from '../components/Modal'
import { LoadError, Loading } from '../components/Status'
import { date, money, plural } from '../utils/format'

const EditModal = ({ title, url, id, toBody, onClose, onSaved, children }) => {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const save = async (e) => {
    e.preventDefault()
    const values = Object.fromEntries(new FormData(e.target))
    setBusy(true)
    setError('')
    try {
      const body = toBody ? toBody(values) : values
      await (id ? api.put(`${url}/${id}`, body) : api.post(url, body))
      toast.success('Saved')
      onSaved()
      onClose()
    } catch (err) {
      setError(errorMessage(err))
      setBusy(false)
    }
  }

  return (
    <Modal title={title} onClose={onClose}>
      <form onSubmit={save}>
        {children}
        {error && <p className="form-error" role="alert">{error}</p>}
        <button className="button wide" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
      </form>
    </Modal>
  )
}

const Bookings = () => {
  const { data, error, loading, reload } = useApi('/bookings')
  const [cancelling, setCancelling] = useState(null)
  if (loading) return <Loading />
  if (error) return <LoadError message={error} onRetry={reload} />

  const confirmed = data.filter((b) => b.status === 'CONFIRMED')
  const revenue = confirmed.reduce((sum, b) => sum + (b.totalAmount ?? 0), 0)

  const cancel = async () => {
    await api.put(`/bookings/${cancelling.id}/cancel`)
    toast.success('Booking cancelled')
    reload()
  }

  return (
    <>
      <p>{plural(confirmed.length, 'confirmed booking')} worth {money(revenue)}, out of {data.length} in total.</p>
      <div className="table-scroll">
        <table>
          <thead>
            <tr><th>Booking</th><th>Traveller</th><th>Trip</th><th>Travel date</th><th className="num">Seats</th><th className="num">Total</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr>
          </thead>
          <tbody>
            {data.map((b) => (
              <tr key={b.id}>
                <td>{b.id}</td>
                <td>{b.travellerName ?? `User ${b.userId}`}<br /><small>{b.travellerEmail}</small></td>
                <td>{b.packageName ?? `Trip ${b.packageId}`}</td>
                <td>{b.travelDate ? date(b.travelDate) : 'Not set'}</td>
                <td className="num">{b.travellers ?? 1}</td>
                <td className="num">{b.totalAmount != null ? money(b.totalAmount) : 'Unknown'}</td>
                <td>{b.status[0] + b.status.slice(1).toLowerCase()}</td>
                <td>
                  {['PENDING', 'CONFIRMED'].includes(b.status) && (
                    <button type="button" className="link" onClick={() => setCancelling(b)}>Cancel</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {cancelling && (
        <ConfirmModal title={`Cancel booking ${cancelling.id}?`} action="Cancel booking" onConfirm={cancel} onClose={() => setCancelling(null)}>
          The seats go back on sale. If the booking was paid online, it is refunded in full.
        </ConfirmModal>
      )}
    </>
  )
}

const Destinations = () => {
  const { data, error, loading, reload } = useApi('/destinations')
  const [editing, setEditing] = useState(null)
  const [deleting, setDeleting] = useState(null)
  if (loading) return <Loading />
  if (error) return <LoadError message={error} onRetry={reload} />

  const remove = async () => {
    await api.delete(`/destinations/${deleting.id}`)
    toast.success('Destination deleted')
    reload()
  }

  return (
    <>
      <button type="button" className="button" onClick={() => setEditing({})}>Add destination</button>
      <div className="table-scroll">
        <table>
          <thead><tr><th>Name</th><th>Region</th><th>Country</th><th><span className="sr-only">Actions</span></th></tr></thead>
          <tbody>
            {data.map((d) => (
              <tr key={d.id}>
                <td>{d.name}</td><td>{d.location}</td><td>{d.country}</td>
                <td className="row-actions">
                  <button type="button" className="link" onClick={() => setEditing(d)}>Edit</button>
                  <button type="button" className="link" onClick={() => setDeleting(d)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {editing && (
        <EditModal
          title={editing.id ? `Edit ${editing.name}` : 'Add destination'}
          url="/destinations"
          id={editing.id}
          onClose={() => setEditing(null)}
          onSaved={reload}
        >
          <label>Name<input name="name" required defaultValue={editing.name} placeholder="Kyoto" /></label>
          <label>Region<input name="location" required defaultValue={editing.location} placeholder="Kansai" /></label>
          <label>Country<input name="country" required defaultValue={editing.country} placeholder="Japan" /></label>
          <label>Description<textarea name="description" rows="3" required maxLength="2000" defaultValue={editing.description} /></label>
        </EditModal>
      )}
      {deleting && (
        <ConfirmModal title={`Delete ${deleting.name}?`} action="Delete destination" onConfirm={remove} onClose={() => setDeleting(null)}>
          This also deletes every package for {deleting.name}. Existing bookings are kept.
        </ConfirmModal>
      )}
    </>
  )
}

const Packages = () => {
  const { data, error, loading, reload } = useApi('/packages')
  const { data: destinations } = useApi('/destinations')
  const [editing, setEditing] = useState(null)
  const [deleting, setDeleting] = useState(null)
  if (loading) return <Loading />
  if (error) return <LoadError message={error} onRetry={reload} />

  const remove = async () => {
    await api.delete(`/packages/${deleting.id}`)
    toast.success('Package deleted')
    reload()
  }

  return (
    <>
      <button type="button" className="button" disabled={!destinations?.length} onClick={() => setEditing({})}>Add package</button>
      {destinations?.length === 0 && <p>Add a destination first.</p>}
      <div className="table-scroll">
        <table>
          <thead><tr><th>Package</th><th>Destination</th><th>Duration</th><th className="num">Price</th><th className="num">Seats left</th><th><span className="sr-only">Actions</span></th></tr></thead>
          <tbody>
            {data.map((p) => (
              <tr key={p.id}>
                <td>{p.packageName}</td><td>{p.destination.name}</td><td>{p.duration}</td>
                <td className="num">{money(p.price)}</td><td className="num">{p.availableSlots}</td>
                <td className="row-actions">
                  <button type="button" className="link" disabled={!destinations} onClick={() => setEditing(p)}>Edit</button>
                  <button type="button" className="link" onClick={() => setDeleting(p)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {editing && (
        <EditModal
          title={editing.id ? `Edit ${editing.packageName}` : 'Add package'}
          url="/packages"
          id={editing.id}
          toBody={(v) => ({ ...v, price: Number(v.price), availableSlots: Number(v.availableSlots), destinationId: Number(v.destinationId) })}
          onClose={() => setEditing(null)}
          onSaved={reload}
        >
          <label>
            Destination
            <select name="destinationId" required defaultValue={editing.destination?.id ?? ''}>
              <option value="" disabled>Choose a destination</option>
              {destinations.map((d) => <option key={d.id} value={d.id}>{d.name}, {d.country}</option>)}
            </select>
          </label>
          <label>Package name<input name="packageName" required defaultValue={editing.packageName} placeholder="Temples and gardens" /></label>
          <label>Duration<input name="duration" required defaultValue={editing.duration} placeholder="6 days" /></label>
          <label>Description<textarea name="description" rows="3" maxLength="2000" defaultValue={editing.description ?? ''} /></label>
          <div className="pair">
            <label>Price per person (₹)<input name="price" type="number" min="1" step="0.01" required defaultValue={editing.price} /></label>
            <label>Seats left<input name="availableSlots" type="number" min="0" required defaultValue={editing.availableSlots} /></label>
          </div>
        </EditModal>
      )}
      {deleting && (
        <ConfirmModal title={`Delete ${deleting.packageName}?`} action="Delete package" onConfirm={remove} onClose={() => setDeleting(null)}>
          It will no longer be on sale. Existing bookings are kept.
        </ConfirmModal>
      )}
    </>
  )
}

const SECTIONS = { Bookings, Destinations, Packages }

const AdminPanel = () => {
  const [section, setSection] = useState('Bookings')
  const Section = SECTIONS[section]
  return (
    <div className="page">
      <h1>Admin</h1>
      <div className="tabs">
        {Object.keys(SECTIONS).map((name) => (
          <button key={name} type="button" aria-pressed={section === name} onClick={() => setSection(name)}>{name}</button>
        ))}
      </div>
      <Section />
    </div>
  )
}

export default AdminPanel
