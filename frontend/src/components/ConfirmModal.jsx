import { useState } from 'react'
import toast from 'react-hot-toast'
import { errorMessage } from '../api/client'
import Modal from './Modal'

/** Asks before something that can't be undone, and stays open if the request fails. */
const ConfirmModal = ({ title, action, onConfirm, onClose, children }) => {
  const [busy, setBusy] = useState(false)

  const confirm = async () => {
    setBusy(true)
    try {
      await onConfirm()
      onClose()
    } catch (e) {
      toast.error(errorMessage(e))
      setBusy(false)
    }
  }

  return (
    <Modal title={title} onClose={onClose}>
      <p>{children}</p>
      <div className="actions">
        <button type="button" className="button danger" onClick={confirm} disabled={busy}>
          {busy ? 'Working…' : action}
        </button>
        <button type="button" className="button secondary" onClick={onClose}>Keep it</button>
      </div>
    </Modal>
  )
}

export default ConfirmModal
