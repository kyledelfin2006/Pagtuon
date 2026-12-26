import { useState } from 'react'
import { Outlet, useNavigate } from 'react-router'
import { api } from '../api/client'
import { messageOf } from '../api/useLoad'
import { AppHeader } from './AppHeader'
import { Alert } from './ui/Alert'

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
      <AppHeader onLogOut={() => void logOut()} />
      <div role="alert" className="container">{error && <Alert tone="error">{error}</Alert>}</div>
      <main id="main" tabIndex={-1}>
        <Outlet />
      </main>
    </>
  )
}
