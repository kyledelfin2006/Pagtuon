import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import type { User } from '../api/types'
import { AccountPage } from './AccountPage'

const user: User = { id: 1, email: 'a@example.com', displayName: 'Ana', role: 'USER' }

beforeEach(() => {
  vi.spyOn(api, 'progress').mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED', 'Log in first.'))
})

function open(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/login" element={<AccountPage key="login" mode="login" />} />
        <Route path="/register" element={<AccountPage key="register" mode="register" />} />
        <Route path="/scenarios" element={<p>The scenarios</p>} />
      </Routes>
    </MemoryRouter>,
  )
}

async function fill(values: Record<string, string>) {
  for (const [label, value] of Object.entries(values)) await userEvent.type(screen.getByLabelText(label), value)
}

test('the password can be shown and hidden again', async () => {
  open('/login')
  const password = screen.getByLabelText('Password')
  expect(password).toHaveAttribute('type', 'password')

  await userEvent.click(screen.getByRole('button', { name: 'Show password' }))
  expect(password).toHaveAttribute('type', 'text')

  await userEvent.click(screen.getByRole('button', { name: 'Hide password' }))
  expect(password).toHaveAttribute('type', 'password')
})

test('an empty form says what is missing next to each field, and sends nothing', async () => {
  const register = vi.spyOn(api, 'register')
  open('/register')

  await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

  expect(screen.getByLabelText('Name')).toHaveAccessibleDescription('Enter your name.')
  expect(screen.getByLabelText('Email')).toHaveAccessibleDescription('Enter your email.')
  expect(screen.getByLabelText('Password')).toHaveAccessibleDescription('Choose a password of at least 8 characters.')
  expect(screen.getByLabelText('Name')).toHaveFocus()
  expect(register).not.toHaveBeenCalled()
})

test('a message goes away once its field changes', async () => {
  open('/register')
  await fill({ Name: 'Ana', Email: 'ana', Password: 'short' })
  await userEvent.click(screen.getByRole('button', { name: 'Create account' }))
  expect(screen.getByLabelText('Email')).toHaveAccessibleDescription('Enter an email like name@example.com.')
  expect(screen.getByLabelText('Password')).toBeInvalid()

  await fill({ Email: '@example.com' })
  expect(screen.getByLabelText('Email')).not.toHaveAccessibleDescription()
  expect(screen.getByLabelText('Password')).toBeInvalid()
})

test('an email that is taken offers to log in', async () => {
  vi.spyOn(api, 'register').mockRejectedValue(new ApiError(409, 'EMAIL_TAKEN', 'Taken.'))
  open('/register')
  await fill({ Name: 'Ana', Email: 'a@example.com', Password: 'correct horse' })
  await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

  expect(await screen.findByRole('link', { name: 'Log in instead' })).toBeInTheDocument()
  expect(screen.getByLabelText('Email')).toHaveFocus()
})

test('a wrong password is reported for the form, without saying which part was wrong', async () => {
  vi.spyOn(api, 'login').mockRejectedValue(new ApiError(401, 'INVALID_CREDENTIALS', 'Wrong email or password.'))
  open('/login')
  await fill({ Email: 'a@example.com', Password: 'nope' })
  await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

  expect(await screen.findByText('Wrong email or password.')).toBeInTheDocument()
  expect(screen.getByRole('alert')).toHaveTextContent('Wrong email or password.')
  expect(screen.getByRole('button', { name: 'Log in' })).toBeEnabled()
})

test('a new account is logged in and taken to the scenarios', async () => {
  const register = vi.spyOn(api, 'register').mockResolvedValue(user)
  const login = vi.spyOn(api, 'login').mockResolvedValue(user)
  open('/register')
  await fill({ Name: 'Ana', Email: 'a@example.com', Password: 'correct horse' })
  await userEvent.click(screen.getByRole('button', { name: 'Create account' }))

  expect(await screen.findByText('The scenarios')).toBeInTheDocument()
  expect(register).toHaveBeenCalledWith('a@example.com', 'correct horse', 'Ana')
  expect(login).toHaveBeenCalledWith('a@example.com', 'correct horse')
})

test('someone who is still logged in does not see the form', async () => {
  vi.spyOn(api, 'progress').mockResolvedValue({ totalXp: 0, level: 1, completedScenarios: [], skills: [] })
  open('/login')

  expect(await screen.findByText('The scenarios')).toBeInTheDocument()
})
