import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import { ProgressPage } from './ProgressPage'

const opening = { from: 'Aling Nena', role: 'Customer', text: 'Help', channel: 'group' as const }

beforeEach(() => {
  vi.spyOn(api, 'track').mockResolvedValue({
    scenarios: [{ id: 's2', title: 'Lost money', skill: 'Can find money', difficulty: 'beginner', xp: 100, status: 'open', opening }],
  })
  vi.spyOn(api, 'progress').mockResolvedValue({
    totalXp: 90,
    level: 1,
    completedScenarios: [{ id: 's1', title: 'Bad errors', xpEarned: 90, completedAt: '2026-12-26T10:00:00Z' }],
    skills: ['Can return useful API errors'],
  })
})

const open = () => render(<ProgressPage />, { wrapper: MemoryRouter })

test('shows the skills, how to earn the next one and the completed scenarios', async () => {
  open()

  expect(await screen.findByRole('heading', { name: 'Can return useful API errors' })).toBeInTheDocument()
  expect(screen.getByRole('heading', { name: 'Your next skill' })).toBeInTheDocument()
  expect(screen.getByText('Lost money')).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Bad errors' })).toHaveAttribute('href', '/scenarios/s1')
  expect(screen.getByText('90 XP')).toBeInTheDocument()
})

test('a new learner sees how to earn the first skill', async () => {
  vi.mocked(api.progress).mockResolvedValue({ totalXp: 0, level: 1, completedScenarios: [], skills: [] })
  open()

  expect(await screen.findByRole('heading', { name: 'Your first skill' })).toBeInTheDocument()
  expect(screen.queryByRole('heading', { name: 'Completed scenarios' })).not.toBeInTheDocument()
})

test('offers to try again after an error', async () => {
  vi.mocked(api.progress).mockRejectedValueOnce(new ApiError(0, 'OFFLINE', 'Pagtuon cannot be reached.'))
  open()

  expect(await screen.findByRole('alert')).toHaveTextContent('Pagtuon cannot be reached.')
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
  expect(await screen.findByRole('heading', { name: 'Can return useful API errors' })).toBeInTheDocument()
})
