import { globSync, readFileSync } from 'node:fs'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import { LandingPage } from './LandingPage'
import { landingScenario, scenarioGroups } from './landingScenario'

function open() {
  render(
    <MemoryRouter>
      <Routes>
        <Route index element={<LandingPage />} />
        <Route path="/scenarios" element={<p>The scenarios</p>} />
      </Routes>
    </MemoryRouter>,
  )
}

test('a visitor can fix the first problem without an account', async () => {
  vi.spyOn(api, 'progress').mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED', 'Log in first.'))
  open()

  await userEvent.click(screen.getByRole('button', { name: 'The server is down' }))
  expect(screen.getByRole('status')).toHaveTextContent('Not quite. The server received the request and replied.')

  await userEvent.click(screen.getByRole('button', { name: /An expected case/ }))
  expect(screen.getByRole('status')).toHaveTextContent("A low balance isn't a server crash.")

  await userEvent.click(screen.getByRole('button', { name: 'Next question' }))
  expect(screen.getByRole('heading', { name: 'Which line hides the real reason?' })).toHaveFocus()
  expect(screen.getByRole('button', { name: 'Submit answer' })).toBeDisabled()

  await userEvent.click(screen.getByRole('radio', { name: /^Line 1/ }))
  await userEvent.click(screen.getByRole('button', { name: 'Submit answer' }))
  expect(screen.getByRole('status')).toHaveTextContent('Not quite. Look for where the response')

  await userEvent.click(screen.getByRole('radio', { name: /^Line 4/ }))
  expect(screen.getByRole('status')).toBeEmptyDOMElement()
  await userEvent.click(screen.getByRole('button', { name: 'Submit answer' }))
  expect(screen.getByRole('status')).toHaveTextContent('Yes. Every failure becomes the same 500')

  expect(screen.queryByText(landingScenario.clearMessage)).not.toBeInTheDocument()
  // It would give away the answer.
  expect(screen.queryByText(/320 pesos/)).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: 'See what changes for Aling Nena' }))
  expect(screen.getByRole('heading', { name: 'Now Aling Nena knows what to do' })).toHaveFocus()
  // At the top of the page too, for whoever scrolls back.
  expect(screen.getAllByText(landingScenario.clearMessage)).toHaveLength(2)
  expect(screen.getAllByText('Balance: 320 pesos')).toHaveLength(2)
  expect(screen.getByRole('link', { name: 'Create an account to finish the scenario' })).toHaveAttribute('href', '/register')
})

test('a visitor can find log in, create account and the way to start', () => {
  vi.spyOn(api, 'progress').mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED', 'Log in first.'))
  open()

  const header = within(screen.getByRole('banner'))
  expect(header.getByRole('link', { name: 'Log in' })).toHaveAttribute('href', '/login')
  expect(header.getByRole('link', { name: 'Create account' })).toHaveAttribute('href', '/register')
  expect(screen.getByRole('figure', { name: 'Server log' })).toHaveTextContent(landingScenario.log)
  for (const link of screen.getAllByRole('link', { name: 'Start learning' })) expect(link).toHaveAttribute('href', '/register')
  expect(screen.getByRole('link', { name: 'Try the first problem' })).toHaveAttribute('href', '#try')
})

test('someone who is still logged in goes straight to the scenarios', async () => {
  vi.spyOn(api, 'progress').mockResolvedValue({ totalXp: 0, level: 1, completedScenarios: [], skills: [] })
  open()

  expect(await screen.findByText('The scenarios')).toBeInTheDocument()
})

test('the text is the same as in the content file', () => {
  const file = JSON.parse(readFileSync('../content/backend/scenarios/001-something-went-wrong.json', 'utf8'))

  const { log, payment, clearMessage, spot, ...rest } = landingScenario
  const { question, lines, correctLine, feedback } = file.steps.spot

  expect(file.evidence[0].content.replace(/ +/g, ' ')).toContain(log)
  expect(file.evidence[0].content).toMatch(new RegExp(`0${payment.time}:\\d\\d +POST /payments +500`))
  expect(file.evidence[1].content).toContain(`send ${payment.amount}`)
  expect(file.evidence[1].content).toContain(`balance is ${payment.balance}`)
  expect(file.steps.message.choices.find((choice: { correct: boolean }) => choice.correct).text).toBe(clearMessage)
  expect(spot).toEqual({ question, lines, correctLine, feedback })
  expect(rest).toEqual({
    title: file.title,
    skill: file.skill,
    messages: file.messages,
    question: file.steps[file.start].question,
    choices: file.steps[file.start].choices,
  })
})

test('the list has every scenario in the content files', () => {
  const files = globSync('../content/backend/scenarios/*.json').map((file) => JSON.parse(readFileSync(file, 'utf8')))
  const listed = scenarioGroups.flatMap(({ difficulty, scenarios }) =>
    scenarios.map((scenario) => ({ ...scenario, difficulty: difficulty.toLowerCase() })),
  )

  expect(listed).toHaveLength(files.length)
  expect(listed).toEqual(
    expect.arrayContaining(files.map(({ title, skill, difficulty }) => ({ title, skill, difficulty }))),
  )
})
