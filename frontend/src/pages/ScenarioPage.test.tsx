import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import type { Scenario, Step } from '../api/types'
import { ScenarioPage } from './ScenarioPage'

const pick: Step = {
  id: 'pick',
  type: 'choice',
  question: 'What is wrong?',
  choices: [
    { id: 'a', text: 'The server' },
    { id: 'b', text: 'The status code' },
  ],
  nextHint: { from: 'Kuya Migs', cost: 10 },
  suggestHint: false,
}

const scenario: Scenario = {
  id: 's1',
  title: 'Payment trouble',
  skill: 'Can read logs',
  xp: 100,
  status: 'open',
  messages: [{ from: 'Kuya Migs', role: 'Senior Developer', text: '<img src=x onerror=alert(1)>', channel: 'group' }],
  evidence: [{ type: 'log', content: 'POST /payments 500' }],
  stepNumber: 2,
  stepCount: 4,
  currentStep: pick,
  requiredLessonId: null,
  revealedHints: [],
}

beforeEach(() => {
  vi.spyOn(api, 'scenario').mockResolvedValue(scenario)
})

async function open() {
  render(
    <MemoryRouter initialEntries={['/scenarios/s1']}>
      <Routes>
        <Route path="/scenarios/:id" element={<ScenarioPage />} />
      </Routes>
    </MemoryRouter>,
  )
  await screen.findByText('What is wrong?')
}

async function choose(name: string) {
  await userEvent.click(screen.getByRole('radio', { name }))
  await userEvent.click(screen.getByRole('button', { name: 'Submit answer' }))
}

test('shows the group chat as text and the evidence', async () => {
  await open()

  const chat = screen.getByRole('log', { name: 'Messages in Payment trouble' })
  expect(within(chat).getByText('<img src=x onerror=alert(1)>')).toBeInTheDocument()
  expect(screen.getByText('POST /payments 500')).toBeInTheDocument()
  expect(screen.getByText('Question 2 of 4')).toBeInTheDocument()
})

test('a wrong answer keeps the step open, and the second one suggests a hint', async () => {
  vi.spyOn(api, 'answer').mockResolvedValue({ correct: false, feedback: 'It replied.', xpEarned: null, nextStepId: 'pick' })
  await open()
  vi.mocked(api.scenario).mockResolvedValue({ ...scenario, currentStep: { ...pick, suggestHint: true } })

  await choose('The server')

  expect(await screen.findByText('It replied.')).toBeInTheDocument()
  expect(await screen.findByText(/Stuck\? Kuya Migs can help/)).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Submit answer' })).toBeEnabled()
})

test('asking for a hint opens a personal chat with the character', async () => {
  const hint = { stepId: 'pick', level: 1, from: 'Kuya Migs', text: 'Read the log', cost: 10 }
  vi.spyOn(api, 'hint').mockResolvedValue(hint)
  await open()
  vi.mocked(api.scenario).mockResolvedValue({
    ...scenario,
    revealedHints: [hint],
    currentStep: { ...pick, nextHint: null },
  })

  await userEvent.click(screen.getByRole('button', { name: /Ask Kuya Migs for a hint Costs 10 XP/ }))

  const chat = await screen.findByRole('log', { name: 'Messages in Kuya Migs' })
  expect(within(chat).getByText('Read the log')).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: /for a hint/ })).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: 'Group chat' }))
  expect(screen.getByRole('log', { name: 'Messages in Payment trouble' })).toBeInTheDocument()
})

test('a right answer waits for Continue, then shows the lesson', async () => {
  vi.spyOn(api, 'answer').mockResolvedValue({ correct: true, feedback: 'Exactly.', xpEarned: null, nextStepId: 'spot' })
  vi.spyOn(api, 'lesson').mockResolvedValue({
    id: 'l1',
    module: 'rest-apis',
    title: 'Codes',
    markdown: '# Codes',
    quickCheck: [{ id: 'q1', question: 'Which?', choices: ['A', 'B'] }],
    passed: false,
  })
  await open()

  await choose('The status code')
  expect(await screen.findByText('Exactly.')).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Continue' })).toHaveFocus()
  expect(screen.getByText('What is wrong?')).toBeInTheDocument()

  vi.mocked(api.scenario).mockResolvedValue({ ...scenario, currentStep: null, requiredLessonId: 'l1' })
  await userEvent.click(screen.getByRole('button', { name: 'Continue' }))
  expect(await screen.findByRole('heading', { name: 'Codes' })).toBeInTheDocument()

  const quiz = vi.spyOn(api, 'quiz').mockResolvedValueOnce({ passed: false, wrongQuestionIds: ['q1'] })
  await userEvent.click(screen.getByRole('radio', { name: 'A' }))
  await userEvent.click(screen.getByRole('button', { name: 'Check answers' }))
  expect(await screen.findByText(/One answer is wrong/)).toBeInTheDocument()

  quiz.mockResolvedValueOnce({ passed: true, wrongQuestionIds: [], explanations: { q1: 'B is right.' } })
  vi.mocked(api.scenario).mockResolvedValue({ ...scenario, currentStep: { ...pick, id: 'next', question: 'Next one?' } })
  await userEvent.click(screen.getByRole('radio', { name: 'B' }))
  await userEvent.click(screen.getByRole('button', { name: 'Check answers' }))
  expect(await screen.findByText('B is right.')).toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: 'Continue' }))
  expect(await screen.findByText('Next one?')).toBeInTheDocument()
})

test.each([
  [75, 'Scenario complete. You earned 75 XP.'],
  [0, 'Replay complete.'],
])('finishing with %i XP says so', async (xpEarned, message) => {
  vi.spyOn(api, 'answer').mockResolvedValue({ correct: true, feedback: 'Done.', xpEarned, nextStepId: null })
  await open()

  await choose('The status code')

  expect(await screen.findByRole('heading', { name: message })).toHaveFocus()
  expect(screen.queryByRole('button', { name: 'Continue' })).not.toBeInTheDocument()
})

test('errors are shown and the page catches up with the server', async () => {
  vi.spyOn(api, 'answer').mockRejectedValue(new ApiError(409, 'STEP_MISMATCH', 'That is not your current step.'))
  await open()
  vi.mocked(api.scenario).mockResolvedValue({ ...scenario, currentStep: { ...pick, id: 'next', question: 'Next one?' } })

  await choose('The server')

  expect(await screen.findByRole('alert')).toHaveTextContent('That is not your current step.')
  expect(await screen.findByText('Next one?')).toBeInTheDocument()
})
