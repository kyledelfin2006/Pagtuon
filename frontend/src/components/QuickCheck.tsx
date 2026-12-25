import { useState } from 'react'
import { api } from '../api/client'
import type { Lesson } from '../api/types'
import { messageOf } from '../api/useLoad'
import { ErrorMessage } from './Layout'

export function QuickCheck({ lesson, onPassed }: { lesson: Lesson; onPassed: () => void }) {
  const [answers, setAnswers] = useState<Record<string, number>>({})
  const [wrong, setWrong] = useState<string[]>([])
  const [passed, setPassed] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function submit() {
    setBusy(true)
    setError(null)
    try {
      const result = await api.quiz(lesson.id, answers)
      setWrong(result.wrongQuestionIds)
      setPassed(result.passed)
      if (result.passed) onPassed()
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
      <h2>Quick check</h2>
      {lesson.quickCheck.map((question) => {
        const isWrong = wrong.includes(question.id)
        return (
          <fieldset key={question.id} disabled={busy}>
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
        {passed && <p className="feedback right">Quick check passed.</p>}
      </div>
      {error && <ErrorMessage message={error} />}
      <button type="submit" disabled={busy || Object.keys(answers).length < lesson.quickCheck.length}>
        {busy ? 'Checking…' : 'Check answers'}
      </button>
    </form>
  )
}
