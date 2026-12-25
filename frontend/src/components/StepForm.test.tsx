import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test, vi } from 'vitest'
import type { Step } from '../api/types'
import { StepForm } from './StepForm'

const base = { id: 's', question: 'What now?', nextHint: null, suggestHint: false }
const choice: Step = {
  ...base,
  type: 'choice',
  choices: [
    { id: 'a', text: 'First' },
    { id: 'b', text: '<b>Second</b>' },
  ],
}

function renderStep(step: Step, disabled = false) {
  const onSubmit = vi.fn()
  render(<StepForm step={step} disabled={disabled} busy={disabled} onSubmit={onSubmit} />)
  return onSubmit
}

test('a choice can be made with the keyboard alone', async () => {
  const onSubmit = renderStep(choice)
  expect(screen.getByRole('button')).toBeDisabled()

  await userEvent.tab()
  await userEvent.keyboard('[Space][ArrowDown][Tab][Enter]')

  expect(onSubmit).toHaveBeenCalledExactlyOnceWith({ choiceId: 'b' })
  expect(screen.getByText('<b>Second</b>')).toBeInTheDocument()
})

test('spotting a bug sends a line number that starts at 1', async () => {
  const onSubmit = renderStep({ ...base, type: 'spot_bug', lines: ['try {', '  pay();', '}'] })

  await userEvent.click(screen.getByRole('radio', { name: 'Line 2: pay();' }))
  await userEvent.click(screen.getByRole('button', { name: 'Submit answer' }))

  expect(onSubmit).toHaveBeenCalledExactlyOnceWith({ line: 2 })
})

test('steps can be ordered with the keyboard, keep focus and announce their place', async () => {
  const onSubmit = renderStep({
    ...base,
    type: 'order_steps',
    items: [
      { id: 'x', text: 'Deploy' },
      { id: 'y', text: 'Test' },
      { id: 'z', text: 'Write' },
    ],
  })
  const up = screen.getByRole('button', { name: 'Move up: Write' })

  up.focus()
  await userEvent.keyboard('[Enter]')
  expect(screen.getByRole('status')).toHaveTextContent('Write is now number 2 of 3.')
  await userEvent.keyboard('[Enter][Enter]')

  expect(up).toHaveFocus()
  expect(up).toHaveAttribute('aria-disabled', 'true')
  await userEvent.click(screen.getByRole('button', { name: 'Submit answer' }))
  expect(onSubmit).toHaveBeenCalledExactlyOnceWith({ order: ['z', 'x', 'y'] })
})

test('nothing can be submitted while a request is running', () => {
  renderStep(choice, true)

  expect(screen.getByRole('button', { name: 'Submitting…' })).toBeDisabled()
  expect(screen.getAllByRole('radio')[0]).toBeDisabled()
})
