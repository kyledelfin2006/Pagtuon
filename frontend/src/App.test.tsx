import { act, cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import { App } from './App'

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status })

test('a second "please log in" reply does not make the app forget where to go after logging in', async () => {
  let signedIn = false
  let lateReply = () => {}
  vi.stubGlobal('fetch', async (path: string) => {
    if (path === '/api/auth/csrf') return json(200, { headerName: 'X-CSRF-TOKEN', token: 'one' })
    if (path === '/api/auth/login') {
      signedIn = true
      return json(200, {})
    }
    if (signedIn && path === '/api/me') return json(200, { displayName: 'Ana' })
    if (signedIn) return path.includes('tracks') ? json(200, { scenarios: [] }) : json(200, { level: 1, totalXp: 0, skills: [], completedScenarios: [] })
    if (path.includes('progress')) await new Promise<void>((resolve) => (lateReply = resolve))
    return json(401, { code: 'UNAUTHENTICATED', message: 'Log in first.' })
  })

  render(<MemoryRouter initialEntries={['/scenarios']}><App /></MemoryRouter>)
  await screen.findByRole('heading', { name: 'Log in' })
  await act(async () => lateReply())

  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'a@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Log in' }))

  expect(await screen.findByRole('heading', { name: 'Dashboard' })).toBeTruthy()
})
