import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import { ProfilePage } from './ProfilePage'

const profile = { displayName: 'Ana', email: 'ana@example.com', role: 'USER' as const, createdAt: '2026-12-15T10:00:00Z' }

beforeEach(() => {
  vi.spyOn(api, 'profile').mockResolvedValue(profile)
  vi.spyOn(api, 'progress').mockResolvedValue({ totalXp: 390, level: 2, completedScenarios: [], skills: ['One', 'Two'] })
  vi.spyOn(api, 'lessons').mockResolvedValue([
    { module: 'rest-apis', lessons: [{ id: 'a', title: 'A', passed: true }, { id: 'b', title: 'B', passed: false }] },
  ])
})

const open = () => render(<ProfilePage />, { wrapper: MemoryRouter })

test('shows the account and what was learned', async () => {
  open()

  expect(await screen.findByRole('heading', { name: 'Ana' })).toBeInTheDocument()
  expect(screen.getByText('ana@example.com')).toBeInTheDocument()
  expect(screen.getByText('Member since December 2026')).toBeInTheDocument()
  expect(screen.getByText('390 XP in total')).toBeInTheDocument()
  expect(screen.getByText('1 of 2')).toBeInTheDocument()
  expect(screen.queryByText('Admin')).not.toBeInTheDocument()
})

test('labels an admin', async () => {
  vi.mocked(api.profile).mockResolvedValue({ ...profile, role: 'ADMIN' })
  open()

  expect(await screen.findByText('Admin')).toBeInTheDocument()
})

test('offers to try again after an error', async () => {
  vi.mocked(api.profile).mockRejectedValueOnce(new ApiError(0, 'OFFLINE', 'Pagtuon cannot be reached.'))
  open()

  expect(await screen.findByRole('alert')).toHaveTextContent('Pagtuon cannot be reached.')
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
  expect(await screen.findByRole('heading', { name: 'Ana' })).toBeInTheDocument()
})
