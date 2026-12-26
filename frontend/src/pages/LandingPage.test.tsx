import { readFileSync } from 'node:fs'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import { LandingPage } from './LandingPage'
import { landingScenario } from './landingScenario'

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

test('a visitor can answer the first question without an account', async () => {
  vi.spyOn(api, 'progress').mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED', 'Log in first.'))
  open()

  await userEvent.click(screen.getByRole('button', { name: 'The server is down' }))
  expect(screen.getByRole('status')).toHaveTextContent('Not quite. The server received the request and replied.')

  await userEvent.click(screen.getByRole('button', { name: /An expected case/ }))
  expect(screen.getByRole('status')).toHaveTextContent("A low balance isn't a server crash.")
  expect(screen.getByRole('link', { name: 'Create an account to fix it' })).toHaveAttribute('href', '/register')
})

test('someone who is still logged in goes straight to the scenarios', async () => {
  vi.spyOn(api, 'progress').mockResolvedValue({ totalXp: 0, level: 1, completedScenarios: [], skills: [] })
  open()

  expect(await screen.findByText('The scenarios')).toBeInTheDocument()
})

test('the text is the same as in the content file', () => {
  const file = JSON.parse(readFileSync('../content/backend/scenarios/001-something-went-wrong.json', 'utf8'))

  const { log, ...rest } = landingScenario

  expect(file.evidence[0].content.replace(/ +/g, ' ')).toContain(log)
  expect(rest).toEqual({
    title: file.title,
    skill: file.skill,
    messages: file.messages,
    question: file.steps[file.start].question,
    choices: file.steps[file.start].choices,
  })
})
