import { SearchX } from 'lucide-react'
import { ButtonLink } from '../components/ui/Button'
import './NotFoundPage.css'

export function NotFoundPage() {
  return (
    <div className="on-ground container not-found">
      <title>Page not found | Pagtuon</title>
      <SearchX aria-hidden="true" />
      <h1>There is no page here</h1>
      <p>The address may be mistyped.</p>
      <ButtonLink to="/scenarios">Go to dashboard</ButtonLink>
    </div>
  )
}
