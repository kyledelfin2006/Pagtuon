import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, expect, test, vi } from 'vitest'
import { HowItWorks } from './HowItWorks'

beforeEach(() => localStorage.clear())

const heading = () => screen.queryByRole('heading', { name: 'How this works' })

test('a new learner sees all four points', () => {
  render(<HowItWorks />)

  expect(heading()).toBeInTheDocument()
  expect(screen.getAllByRole('listitem').map((item) => item.querySelector('strong')?.textContent)).toEqual([
    'Your role.',
    'The screen.',
    'Lessons.',
    'XP.',
  ])
})

test('it stays dismissed on the next visit and can be opened again', async () => {
  const { unmount } = render(<HowItWorks />)
  await userEvent.click(screen.getByRole('button', { name: 'Got it' }))
  expect(heading()).not.toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'How this works' })).toHaveFocus()

  unmount()
  render(<HowItWorks />)
  expect(heading()).not.toBeInTheDocument()

  await userEvent.click(screen.getByRole('button', { name: 'How this works' }))
  expect(heading()).toHaveFocus()
})

test('it still opens and closes when the browser blocks storage', async () => {
  const blocked = () => {
    throw new DOMException('Blocked', 'SecurityError')
  }
  vi.stubGlobal('localStorage', { getItem: blocked, setItem: blocked })
  render(<HowItWorks />)

  await userEvent.click(screen.getByRole('button', { name: 'Got it' }))
  expect(heading()).not.toBeInTheDocument()
})
