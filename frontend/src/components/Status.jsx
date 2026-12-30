export const Loading = () => <p className="status" role="status">Loading…</p>

export const LoadError = ({ message, onRetry }) => (
  <div className="status" role="alert">
    <p>{message}</p>
    <button type="button" className="button secondary" onClick={onRetry}>Try again</button>
  </div>
)
