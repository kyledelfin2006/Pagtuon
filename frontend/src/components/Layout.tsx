import { useState } from 'react'
import { Link, NavLink, Outlet, useNavigate } from 'react-router'
import { api } from '../api/client'
import { messageOf } from '../api/useLoad'
import { Brand } from './Brand'

export function Layout() {
  const navigate = useNavigate()
  const [error, setError] = useState<string | null>(null)

  async function logOut() {
    try {
      await api.logout()
      navigate('/login')
    } catch (failure) {
      setError(messageOf(failure))
    }
  }

  return (
    <>
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      <header className="site-header">
        <Link to="/" className="brand-link">
          <Brand />
        </Link>
        <nav aria-label="Main">
          <NavLink to="/" end>
            Scenarios
          </NavLink>
          <NavLink to="/lessons">Lessons</NavLink>
          <NavLink to="/progress">Progress</NavLink>
        </nav>
        <button type="button" className="quiet" onClick={logOut}>
          Log out
        </button>
      </header>
      {error && <ErrorMessage message={error} />}
      <main id="main" tabIndex={-1}>
        <Outlet />
      </main>
    </>
  )
}

export function ErrorMessage({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="error" role="alert">
      <p>{message}</p>
      {onRetry && (
        <button type="button" className="secondary" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  )
}

/** What a page shows before its data arrives, or when it does not. */
export function Waiting({ error, onRetry }: { error: string | null; onRetry: () => void }) {
  return error ? (
    <ErrorMessage message={error} onRetry={onRetry} />
  ) : (
    <p className="loading" role="status">
      Loading…
    </p>
  )
}
