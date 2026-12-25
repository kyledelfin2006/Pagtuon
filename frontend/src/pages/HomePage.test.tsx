import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { expect, test, vi } from 'vitest'
import { api } from '../api/client'
import { HomePage } from './HomePage'

test('shows how hard each scenario is, also while it is locked', async () => {
  vi.spyOn(api, 'progress').mockResolvedValue({ totalXp: 0, level: 1, completedScenarios: [], skills: [] })
  vi.spyOn(api, 'track').mockResolvedValue({
    scenarios: [
      { id: 's1', title: 'Payment trouble', skill: 'Can read logs', difficulty: 'beginner', xp: 100, status: 'open' },
      { id: 's2', title: 'Lost money', skill: 'Can retry', difficulty: 'advanced', xp: 100, status: 'locked' },
    ],
  })

  render(<HomePage />, { wrapper: MemoryRouter })

  expect(await screen.findByRole('link', { name: /Payment trouble Beginner/ })).toBeInTheDocument()
  expect(screen.getByText('Advanced')).toBeInTheDocument()
})
