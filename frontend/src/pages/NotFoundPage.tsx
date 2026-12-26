import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <div className="page">
      <title>Page not found | Pagtuon</title>
      <h1>There is no page here</h1>
      <p>
        The address may be mistyped. <Link to="/scenarios">Go to scenarios</Link>
      </p>
    </div>
  )
}
