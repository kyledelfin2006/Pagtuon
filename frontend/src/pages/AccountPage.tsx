import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { api } from '../api/client'
import { messageOf } from '../api/useLoad'
import { Brand } from '../components/Brand'
import { ErrorMessage } from '../components/Layout'
import { DESCRIPTION, Slogan } from '../components/Pitch'

export function AccountPage({ mode }: { mode: 'login' | 'register' }) {
  const navigate = useNavigate()
  const location = useLocation()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const registering = mode === 'register'
  const title = registering ? 'Create your account' : 'Log in'

  async function submit(form: FormData) {
    const email = String(form.get('email'))
    const password = String(form.get('password'))
    setBusy(true)
    setError(null)
    try {
      if (registering) await api.register(email, password, String(form.get('displayName')))
      await api.login(email, password)
      navigate(location.state?.from ?? '/scenarios', { replace: true })
    } catch (failure) {
      setError(messageOf(failure))
      setBusy(false)
    }
  }

  return (
    <main className="account">
      <title>{`${title} | Pagtuon`}</title>
      <div className="account-pitch">
        <p className="lettering">
          <Slogan />
        </p>
        <p className="lead">{DESCRIPTION}</p>
      </div>
      <div className="account-form">
        <Link to="/" className="brand-link">
          <Brand />
        </Link>
        <h1>{title}</h1>
        <form
          onSubmit={(event) => {
            event.preventDefault()
            void submit(new FormData(event.currentTarget))
          }}
        >
          {registering && (
            <label>
              Name
              <input name="displayName" autoComplete="name" maxLength={50} required />
            </label>
          )}
          <label>
            Email
            <input name="email" type="email" autoComplete="email" maxLength={254} required />
          </label>
          <label>
            Password
            <input
              name="password"
              type="password"
              autoComplete={registering ? 'new-password' : 'current-password'}
              minLength={registering ? 8 : undefined}
              maxLength={72}
              aria-describedby={registering ? 'password-rule' : undefined}
              required
            />
          </label>
          {registering && (
            <p id="password-rule" className="note">
              Use at least 8 characters.
            </p>
          )}
          {error && <ErrorMessage message={error} />}
          <button type="submit" disabled={busy}>
            {busy ? 'One moment…' : registering ? 'Create account' : 'Log in'}
          </button>
        </form>
        <p>
          {registering ? (
            <>
              Already have an account? <Link to="/login" state={location.state}>Log in</Link>
            </>
          ) : (
            <>
              New here? <Link to="/register" state={location.state}>Create an account</Link>
            </>
          )}
        </p>
      </div>
    </main>
  )
}
