import { type FormEvent, type ReactNode, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { api, ApiError } from '../api/client'
import { messageOf } from '../api/useLoad'
import { useSkipWhenLoggedIn } from '../api/useSkipWhenLoggedIn'
import { Brand } from '../components/Brand'
import { ThemeToggle } from '../components/ThemeToggle'
import { Alert } from '../components/ui/Alert'
import { Button } from '../components/ui/Button'
import { Field, PasswordField } from '../components/ui/Field'
import './AccountPage.css'

type FieldName = 'displayName' | 'email' | 'password'
type Errors = Partial<Record<FieldName | 'form', ReactNode>>

const MIN_PASSWORD = 8
/** The server counts bytes, so accents and emoji take more than one. */
const MAX_PASSWORD_BYTES = 72

const EMAIL_INVALID = 'Enter an email like name@example.com.'
const NAME_INVALID = 'Enter a name of up to 50 characters.'

export function AccountPage({ mode }: { mode: 'login' | 'register' }) {
  const navigate = useNavigate()
  const location = useLocation()
  const [busy, setBusy] = useState(false)
  const [errors, setErrors] = useState<Errors>({})
  const registering = mode === 'register'
  const title = registering ? 'Create account' : 'Log in'
  // Whoever was sent here by a page that needs an account is certainly not logged in.
  useSkipWhenLoggedIn(!location.state?.from)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const data = new FormData(form)
    const email = String(data.get('email')).trim()
    const password = String(data.get('password'))
    const displayName = String(data.get('displayName') ?? '').trim()

    const showErrors = (found: Errors) => {
      setErrors(found)
      const first = (['displayName', 'email', 'password'] as const).find((name) => found[name])
      if (first) (form.elements.namedItem(first) as HTMLInputElement).focus()
    }

    const found: Errors = {}
    if (registering && !displayName) found.displayName = 'Enter your name.'
    if (!email) found.email = 'Enter your email.'
    else if (!(form.elements.namedItem('email') as HTMLInputElement).validity.valid) found.email = EMAIL_INVALID
    if (!password) found.password = registering ? `Choose a password of at least ${MIN_PASSWORD} characters.` : 'Enter your password.'
    else if (registering && password.length < MIN_PASSWORD) found.password = `Use at least ${MIN_PASSWORD} characters.`
    else if (registering && new TextEncoder().encode(password).length > MAX_PASSWORD_BYTES)
      found.password = 'This password is too long. Use a shorter one.'
    showErrors(found)
    if (Object.keys(found).length > 0) return

    setBusy(true)
    try {
      if (registering) await api.register(email, password, displayName)
      await api.login(email, password)
      navigate(location.state?.from ?? '/scenarios', { replace: true })
    } catch (failure) {
      setBusy(false)
      showErrors(errorsFrom(failure, location.state))
    }
  }

  const clear = (name: FieldName) => () => errors[name] && setErrors({ ...errors, [name]: undefined })

  return (
    <div className="on-ground account-page">
      <title>{`${title} | Pagtuon`}</title>
      <div className="account-theme">
        <ThemeToggle />
      </div>
      <main>
        <Link to="/" className="account-brand">
          <Brand />
        </Link>
        <div className="account-card">
          <h1>{title}</h1>
          {/* noValidate: the browser's own bubbles vanish and can't be styled, so the messages are ours. */}
          <form noValidate onSubmit={(event) => void submit(event)}>
            <div role="alert">{errors.form && <Alert tone="error">{errors.form}</Alert>}</div>
            {registering && (
              <Field
                name="displayName"
                label="Name"
                autoComplete="name"
                maxLength={50}
                required
                error={errors.displayName}
                onChange={clear('displayName')}
              />
            )}
            <Field
              name="email"
              label="Email"
              type="email"
              autoComplete="email"
              maxLength={254}
              required
              error={errors.email}
              onChange={clear('email')}
            />
            <PasswordField
              name="password"
              label="Password"
              autoComplete={registering ? 'new-password' : 'current-password'}
              required
              hint={registering ? `At least ${MIN_PASSWORD} characters.` : undefined}
              error={errors.password}
              onChange={clear('password')}
            />
            <Button type="submit" disabled={busy}>
              {busy ? (registering ? 'Creating account…' : 'Logging in…') : title}
            </Button>
          </form>
          <p className="account-switch">
            {registering ? 'Already have an account?' : 'New to Pagtuon?'}{' '}
            <Link to={registering ? '/login' : '/register'} state={location.state}>
              {registering ? 'Log in' : 'Create account'}
            </Link>
          </p>
        </div>
      </main>
    </div>
  )
}

/** Puts what the server refused next to the field it is about. The server names the field first in its message. */
function errorsFrom(failure: unknown, state: unknown): Errors {
  const message = messageOf(failure)
  if (!(failure instanceof ApiError)) return { form: message }
  if (failure.code === 'EMAIL_TAKEN') {
    return {
      email: (
        <>
          An account with this email already exists. <Link to="/login" state={state}>Log in instead</Link>
        </>
      ),
    }
  }
  if (failure.code === 'INVALID_REQUEST') {
    if (message.startsWith('email ')) return { email: EMAIL_INVALID }
    if (message.startsWith('displayName ')) return { displayName: NAME_INVALID }
    if (message.startsWith('password ')) return { password: 'Use 8 to 72 characters.' }
  }
  return { form: message }
}
