import { Alert } from './Alert'
import { Button } from './Button'
import './LoadState.css'

/** What a page shows before its data arrives, or when it does not. */
export function LoadState({ error, onRetry }: { error: string | null; onRetry: () => void }) {
  if (error) {
    return (
      <div className="load-error" role="alert">
        <Alert tone="error">{error}</Alert>
        <Button onClick={onRetry}>Try again</Button>
      </div>
    )
  }
  return (
    <div className="skeleton" role="status">
      <span className="visually-hidden">Loading…</span>
      <span />
      <span />
      <span />
    </div>
  )
}
