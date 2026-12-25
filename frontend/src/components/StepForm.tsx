import { useState } from 'react'
import type { Answer, Step } from '../api/types'
import { ChoiceInput } from './ChoiceInput'
import { OrderStepsInput } from './OrderStepsInput'
import { SpotBugInput } from './SpotBugInput'

type Props = {
  step: Step
  /** True while a request is running or after the right answer. */
  disabled: boolean
  busy: boolean
  onSubmit: (answer: Answer) => void
}

/** Use the step id as the key, so that each step starts without an answer. */
export function StepForm({ step, disabled, busy, onSubmit }: Props) {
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
      <button type="submit" disabled={disabled || !answer}>
        {busy ? 'Submitting…' : 'Submit answer'}
      </button>
    </form>
  )
}
