import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'
import { api, errorMessage, useApi } from '../api/client'
import ConfirmModal from '../components/ConfirmModal'
import Modal from '../components/Modal'
import Rating from '../components/Rating'
import { LoadError, Loading } from '../components/Status'
import { getUser } from '../utils/authUtils'
import { date } from '../utils/format'

const RATINGS = ['Excellent', 'Good', 'Average', 'Poor', 'Terrible']

const ReviewModal = ({ packages, onClose, onSaved }) => {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const post = async (e) => {
    e.preventDefault()
    const form = new FormData(e.target)
    setBusy(true)
    setError('')
    try {
      await api.post('/reviews', {
        packageId: Number(form.get('packageId')),
        rating: Number(form.get('rating')),
        comment: form.get('comment'),
      })
      toast.success('Review posted')
      onSaved()
    } catch (err) {
      setError(errorMessage(err))
      setBusy(false)
    }
  }

  return (
    <Modal title="Write a review" onClose={onClose}>
      <form onSubmit={post}>
        <label>
          Trip
          <select name="packageId" required defaultValue="">
            <option value="" disabled>Choose a trip</option>
            {packages.map((p) => <option key={p.id} value={p.id}>{p.packageName}, {p.destination.name}</option>)}
          </select>
        </label>
        <label>
          Rating
          <select name="rating" defaultValue="5">
            {RATINGS.map((name, i) => <option key={name} value={5 - i}>{5 - i}, {name.toLowerCase()}</option>)}
          </select>
        </label>
        <label>
          What was it like?
          <textarea name="comment" rows="4" required maxLength="1000" />
        </label>
        {error && <p className="form-error" role="alert">{error}</p>}
        <button className="button wide" disabled={busy}>{busy ? 'Posting…' : 'Post review'}</button>
      </form>
    </Modal>
  )
}

const MyReviews = () => {
  const navigate = useNavigate()
  const user = getUser()
  const [onlyMine, setOnlyMine] = useState(false)
  const [writing, setWriting] = useState(false)
  const [deleting, setDeleting] = useState(null)
  const { data: reviews, error, loading, reload } = useApi('/reviews')
  const { data: packages } = useApi('/packages')

  const shown = (reviews ?? []).filter((r) => !onlyMine || r.userId === user?.id)
  const tripName = (id) => packages?.find((p) => p.id === id)?.packageName ?? 'A past trip'

  const remove = async () => {
    await api.delete(`/reviews/${deleting.id}`)
    toast.success('Review deleted')
    reload()
  }

  return (
    <div className="page narrow">
      <div className="page-head">
        <h1>Reviews</h1>
        <button
          type="button"
          className="button"
          disabled={!packages}
          onClick={() => (user ? setWriting(true) : navigate('/login', { state: { from: '/my-reviews' } }))}
        >
          Write a review
        </button>
      </div>
      {user && (
        <label className="check">
          <input type="checkbox" checked={onlyMine} onChange={(e) => setOnlyMine(e.target.checked)} />
          Show only my reviews
        </label>
      )}

      {loading && <Loading />}
      {error && <LoadError message={error} onRetry={reload} />}
      {reviews && shown.length === 0 && (
        <p className="status">{onlyMine ? "You haven't written a review yet." : 'No reviews yet. Yours could be the first.'}</p>
      )}

      <ul className="reviews">
        {shown.map((r) => (
          <li key={r.id}>
            <h2>{tripName(r.packageId)}</h2>
            <Rating value={r.rating} />
            <p>{r.comment}</p>
            <p className="meta">
              <span>{r.authorName ?? 'A traveller'}, {date(r.reviewDate)}</span>
              {(user?.isAdmin || r.userId === user?.id) && (
                <button type="button" className="link" onClick={() => setDeleting(r)}>Delete</button>
              )}
            </p>
          </li>
        ))}
      </ul>

      {writing && (
        <ReviewModal packages={packages} onClose={() => setWriting(false)} onSaved={() => { setWriting(false); reload() }} />
      )}
      {deleting && (
        <ConfirmModal title="Delete this review?" action="Delete review" onConfirm={remove} onClose={() => setDeleting(null)}>
          It will be removed for everyone. This can't be undone.
        </ConfirmModal>
      )}
    </div>
  )
}

export default MyReviews
