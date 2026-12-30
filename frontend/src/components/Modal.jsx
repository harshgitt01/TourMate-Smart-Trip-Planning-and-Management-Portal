import { useEffect, useId, useRef } from 'react'

/** Uses the native dialog, which handles focus, Escape and the page behind it. */
const Modal = ({ title, onClose, children }) => {
  const ref = useRef(null)
  const titleId = useId()

  useEffect(() => {
    const dialog = ref.current
    dialog.showModal()
    return () => dialog.close()
  }, [])

  return (
    <dialog
      ref={ref}
      aria-labelledby={titleId}
      onCancel={(e) => {
        e.preventDefault()
        onClose()
      }}
    >
      <div className="dialog-head">
        <h2 id={titleId}>{title}</h2>
        <button type="button" className="link" onClick={onClose}>Close</button>
      </div>
      {children}
    </dialog>
  )
}

export default Modal
