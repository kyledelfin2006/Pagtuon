import { type ReactNode, useState } from 'react'
import type { Answer, Step } from '../api/types'
import { ChoiceInput } from './ChoiceInput'
import { OrderStepsInput } from './OrderStepsInput'
import { SpotBugInput } from './SpotBugInput'
import './StepForm.css'
import { Button } from './ui/Button'

type Props = {
  step: Step
  /** True while a request is running or after the right answer. */
  disabled: boolean
  busy: boolean
  onSubmit: (answer: Answer) => void
  /** What to do once the step is answered. Takes the place of the submit button. Null for nothing. */
  next?: ReactNode
  /** Feedback on the answer. */
  children?: ReactNode
}

/** Use the step id as the key, so that each step starts without an answer. */
export function StepForm({ step, disabled, busy, onSubmit, next, children }: Props) {
  const [answer, setAnswer] = useState<Answer | null>(
    step.type === 'order_steps' ? { order: step.items.map((item) => item.id) } : null,
  )

  return (
    <form
      className="step"
      onSubmit={(event) => {
        event.preventDefault()
        if (answer && !disabled) onSubmit(answer)
      }}
    >
      <fieldset disabled={disabled}>
        <legend>{step.question}</legend>
        {step.type === 'choice' && (
          <ChoiceInput
            options={step.choices}
            name={step.id}
            value={answer && 'choiceId' in answer ? answer.choiceId : null}
            onChange={(choiceId) => setAnswer({ choiceId })}
          />
        )}
        {step.type === 'spot_bug' && (
          <SpotBugInput
            lines={step.lines}
            name={step.id}
            value={answer && 'line' in answer ? answer.line : null}
            onChange={(line) => setAnswer({ line })}
          />
        )}
        {step.type === 'order_steps' && answer && 'order' in answer && (
          <OrderStepsInput items={step.items} order={answer.order} onChange={(order) => setAnswer({ order })} />
        )}
      </fieldset>
      {children}
      {next !== null && (
        <div className="step-action">
          {next ?? (
            <Button type="submit" disabled={disabled || !answer}>
              {busy ? 'Submitting…' : 'Submit answer'}
            </Button>
          )}
        </div>
      )}
    </form>
  )
}
