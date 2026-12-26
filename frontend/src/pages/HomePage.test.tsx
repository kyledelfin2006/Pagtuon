import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { beforeEach, expect, test, vi } from 'vitest'
import { api } from '../api/client'
import type { Difficulty, ScenarioStatus, ScenarioSummary } from '../api/types'
import { HomePage } from './HomePage'

function scenario(id: string, title: string, status: ScenarioStatus, difficulty: Difficulty): ScenarioSummary {
  const opening = { from: 'Aling Nena', role: 'Customer', text: `Help with ${title}`, channel: 'group' as const }
  return { id, title, skill: `Can fix ${title}`, difficulty, xp: 100, status, opening }
}

beforeEach(async () => {
  vi.spyOn(api, 'progress').mockResolvedValue({ totalXp: 100, level: 1, completedScenarios: [], skills: [] })
  vi.spyOn(api, 'track').mockResolvedValue({
    scenarios: [
      scenario('s1', 'Bad errors', 'done', 'beginner'),
      scenario('s2', 'Lost money', 'open', 'intermediate'),
      scenario('s3', 'Slow page', 'locked', 'advanced'),
    ],
  })
  render(<HomePage />, { wrapper: MemoryRouter })
  await screen.findByRole('heading', { name: 'Backend scenarios' })
})

test('shows what is done, what is open and what unlocks the rest', () => {
  expect(screen.getByRole('link', { name: 'Bad errors' })).toHaveAttribute('href', '/scenarios/s1')
  expect(screen.getByRole('heading', { name: 'Lost money' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Open scenario: Lost money' })).toHaveAttribute('href', '/scenarios/s2')
  expect(screen.getByText('Help with Lost money')).toBeInTheDocument()
  expect(screen.queryByRole('link', { name: /Slow page/ })).not.toBeInTheDocument()
  expect(screen.getByText(/Unlocks after Lost money/)).toBeInTheDocument()
  expect(screen.getByText('200 XP to level 2')).toBeInTheDocument()
})

test('shows how hard each scenario is, also while it is locked', () => {
  expect(screen.getByText('Beginner')).toBeInTheDocument()
  expect(screen.getByText('Intermediate')).toBeInTheDocument()
  expect(screen.getByText('Advanced')).toBeInTheDocument()
})
