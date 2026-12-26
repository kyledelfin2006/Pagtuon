import { useState } from 'react'
import { api } from '../api/client'
import type { Lesson } from '../api/types'
import { messageOf } from '../api/useLoad'
import { ErrorMessage } from './Layout'

type Props = {
  lesson: Lesson
  /** Shows a Continue button after passing, so that the explanations can be read first. */
  onContinue?: () => void
}

export function QuickCheck({ lesson, onContinue }: Props) {
  const [answers, setAnswers] = useState<Record<string, number>>({})
  const [wrong, setWrong] = useState<string[]>([])
  const [explanations, setExplanations] = useState<Record<string, string> | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function submit() {
    setBusy(true)
    setError(null)
    try {
      const result = await api.quiz(lesson.id, answers)
      setWrong(result.wrongQuestionIds)
      if (result.passed) setExplanations(result.explanations ?? {})
    } catch (failure) {
      setError(messageOf(failure))
    } finally {
      setBusy(false)
    }
  }

  return (
    <form
      className="quick-check"
      onSubmit={(event) => {
        event.preventDefault()
        void submit()
      }}
    >
      <h2 id="quick-check" tabIndex={-1}>
        Quick check
      </h2>
      {lesson.quickCheck.map((question) => {
        const isWrong = wrong.includes(question.id)
        return (
          <fieldset key={question.id} disabled={busy || explanations !== null}>
            <legend>{question.question}</legend>
            <div className="choices inline">
              {question.choices.map((choice, index) => (
                <label key={index}>
                  <input
                    type="radio"
                    name={question.id}
                    checked={answers[question.id] === index}
                    onChange={() => {
                      setAnswers({ ...answers, [question.id]: index })
                      setWrong(wrong.filter((id) => id !== question.id))
                    }}
                  />
                  <span>{choice}</span>
                </label>
              ))}
            </div>
            {isWrong && <p className="wrong-note">Not this one. Look at the lesson again.</p>}
            {explanations?.[question.id] && <p className="explanation">{explanations[question.id]}</p>}
          </fieldset>
        )
      })}
      <div role="status">
        {wrong.length > 0 && (
          <p className="feedback wrong">
            {wrong.length === 1 ? 'One answer is wrong.' : `${wrong.length} answers are wrong.`} You can try as
            often as you like.
          </p>
        )}
        {explanations && <p className="feedback right">Quick check passed.</p>}
      </div>
      {error && <ErrorMessage message={error} />}
      {!explanations && (
        <button type="submit" disabled={busy || Object.keys(answers).length < lesson.quickCheck.length}>
          {busy ? 'Checking…' : 'Check answers'}
        </button>
      )}
      {explanations && onContinue && (
        <button type="button" autoFocus onClick={onContinue}>
          Continue
        </button>
      )}
    </form>
  )
}
