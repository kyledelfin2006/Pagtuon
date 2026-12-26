import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import type { Difficulty, Scenario, ScenarioStatus, ScenarioSummary } from '../api/types'
import { HomePage } from './HomePage'

function scenario(id: string, title: string, status: ScenarioStatus, difficulty: Difficulty): ScenarioSummary {
  const opening = { from: 'Aling Nena', role: 'Customer', text: `Help with ${title}`, channel: 'group' as const }
  return { id, title, skill: `Can fix ${title}`, difficulty, xp: 100, status, opening }
}

const details = (changes: Partial<Scenario>): Scenario => ({
  id: 's2',
  title: 'Lost money',
  skill: 'Can fix Lost money',
  xp: 100,
  status: 'open',
  messages: [],
  evidence: [],
  stepNumber: 1,
  stepCount: 6,
  currentStep: null,
  requiredLessonId: null,
  revealedHints: [],
  ...changes,
})

const scenarios = [
  scenario('s1', 'Bad errors', 'done', 'beginner'),
  scenario('s2', 'Lost money', 'open', 'intermediate'),
  scenario('s3', 'Slow page', 'locked', 'advanced'),
]

beforeEach(() => {
  vi.spyOn(api, 'progress').mockResolvedValue({ totalXp: 100, level: 1, completedScenarios: [], skills: [] })
  vi.spyOn(api, 'track').mockResolvedValue({ scenarios })
  vi.spyOn(api, 'scenario').mockResolvedValue(details({}))
})

const open = () => render(<HomePage />, { wrapper: MemoryRouter })

test('offers the next scenario, and shows which are done or locked', async () => {
  open()

  expect(await screen.findByRole('link', { name: 'Start: Lost money' })).toHaveAttribute('href', '/scenarios/s2')
  expect(screen.getByText('Help with Lost money')).toBeInTheDocument()
  expect(screen.getByText('6 questions, up to 100 XP')).toBeInTheDocument()
  expect(screen.getByText('200 XP to level 2')).toBeInTheDocument()
  expect(screen.getByText('1 of 3 done')).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Practise again: Bad errors' })).toHaveAttribute('href', '/scenarios/s1')
  expect(screen.queryByRole('link', { name: /Slow page/ })).not.toBeInTheDocument()

  const rows = within(screen.getByRole('list')).getAllByRole('listitem')
  expect(rows[0]).toHaveTextContent('Bad errors, DoneBeginner')
  expect(rows[1]).toHaveTextContent('Lost money, Up nextIntermediate')
  expect(rows[2]).toHaveTextContent('Slow page, LockedAdvanced')
})

test('a scenario that was started shows how far it is', async () => {
  vi.mocked(api.scenario).mockResolvedValue(details({ stepNumber: 3 }))
  open()

  expect(await screen.findByRole('link', { name: 'Continue: Lost money' })).toBeInTheDocument()
  expect(screen.getByText('Question 3 of 6')).toBeInTheDocument()
  expect(screen.getByRole('progressbar', { name: 'Questions answered in Lost money' })).toHaveAttribute('value', '2')
})

test('works without knowing how far the scenario is', async () => {
  vi.mocked(api.scenario).mockRejectedValue(new ApiError(500, 'INTERNAL_ERROR', 'Broken.'))
  open()

  expect(await screen.findByRole('link', { name: 'Start: Lost money' })).toBeInTheDocument()
  expect(screen.getByText('Up to 100 XP')).toBeInTheDocument()
})

test('says so when every scenario is done', async () => {
  vi.mocked(api.track).mockResolvedValue({ scenarios: [scenarios[0]!] })
  open()

  expect(await screen.findByRole('heading', { name: 'You finished every scenario' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'See your progress' })).toHaveAttribute('href', '/progress')
  expect(api.scenario).not.toHaveBeenCalled()
})

test('shows that it is loading, and offers to try again after an error', async () => {
  vi.mocked(api.track).mockRejectedValueOnce(new ApiError(0, 'OFFLINE', 'Pagtuon cannot be reached.'))
  open()

  expect(screen.getByRole('status')).toHaveTextContent('Loading…')
  expect(await screen.findByRole('alert')).toHaveTextContent('Pagtuon cannot be reached.')

  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
  expect(await screen.findByRole('link', { name: 'Start: Lost money' })).toBeInTheDocument()
})
