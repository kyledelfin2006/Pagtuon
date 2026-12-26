import { CircleAlert, CircleCheck } from 'lucide-react'
import type { ReactNode } from 'react'
import './Alert.css'

/** Shows a result. Put it in an element with role="status" or role="alert" that is already on the page. */
export function Alert({ tone, children }: { tone: 'success' | 'error'; children: ReactNode }) {
  const Icon = tone === 'success' ? CircleCheck : CircleAlert
  return (
    <div className={`alert alert-${tone}`}>
      <Icon aria-hidden="true" />
      <div>{children}</div>
    </div>
  )
}
