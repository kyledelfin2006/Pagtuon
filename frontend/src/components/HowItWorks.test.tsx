import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeAll, expect, test } from 'vitest'
import { HowItWorks } from './HowItWorks'

// jsdom has no modal dialogs. The browser tests cover the real one.
beforeAll(() => {
  HTMLDialogElement.prototype.showModal = function () {
    this.open = true
  }
  HTMLDialogElement.prototype.close = function () {
    this.open = false
  }
})

test('the explanation opens only when asked for, and closes again', async () => {
  render(<HowItWorks />)
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

  await userEvent.click(screen.getByRole('button', { name: 'How this works' }))
  expect(screen.getByRole('dialog', { name: 'How this works' })).toBeInTheDocument()
  expect(screen.getAllByRole('listitem').map((item) => item.querySelector('strong')?.textContent)).toEqual([
    'Your role.',
    'The screen.',
    'Lessons.',
    'XP.',
  ])

  await userEvent.click(screen.getByRole('button', { name: 'Got it' }))
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
})
