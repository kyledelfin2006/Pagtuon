import { CircleCheck, CircleX, SquareTerminal } from 'lucide-react'
import { useState } from 'react'
import { landingScenario as scenario } from '../../pages/landingScenario'
import { ChatMessage } from '../ChatMessage'
import { SpotBugInput } from '../SpotBugInput'
import '../StepForm.css'
import { Alert } from '../ui/Alert'
import { Button, ButtonLink } from '../ui/Button'
import { CustomerScreen } from './CustomerScreen'
import './TryScenario.css'

/** The complaint, what is needed, and the advice that leads to the log. */
const CHAT = ['Aling Nena', "Ma'am Reyes", 'Kuya Migs']

/** Moves the keyboard and screen readers along when a new part replaces the button that was pressed. */
const focusOnArrival = (heading: HTMLElement | null) => heading?.focus()

type Props = { fixed: boolean; onFixed: () => void }

/** The first problem, playable without an account. */
export function TryScenario({ fixed, onFixed }: Props) {
  const [diagnosed, setDiagnosed] = useState(false)
  return (
    <div className="try">
      <Evidence />
      <div className="try-task">
        {fixed ? <Outcome /> : diagnosed ? <SpotLine onDone={onFixed} /> : <Diagnose onDone={() => setDiagnosed(true)} />}
      </div>
    </div>
  )
}

function Evidence() {
  const [request, status, exception] = scenario.log.split(/ (500) /)
  return (
    <section className="try-evidence" aria-label="Chat and server log">
      <ol>
        {scenario.messages
          .filter((message) => CHAT.includes(message.from))
          .map((message) => (
            <li key={message.from}>
              <ChatMessage {...message} />
            </li>
          ))}
      </ol>
      <figure className="try-log" aria-labelledby="try-log-title">
        <figcaption id="try-log-title">
          <SquareTerminal aria-hidden="true" />
          Server log
        </figcaption>
        <p>
          {request} <mark>{status}</mark> {exception}
        </p>
      </figure>
    </section>
  )
}

function Diagnose({ onDone }: { onDone: () => void }) {
  const [picked, setPicked] = useState<string | null>(null)
  const answer = scenario.choices.find((choice) => choice.id === picked)
  return (
    <>
      <p className="try-count">Question 1 of 2</p>
      <h3>{scenario.question}</h3>
      <div className="try-choices">
        {scenario.choices.map((choice) => {
          const isPicked = choice.id === picked
          return (
            <button
              key={choice.id}
              type="button"
              className={`try-choice ${isPicked ? (choice.correct ? 'picked-right' : 'picked-wrong') : ''}`}
              aria-pressed={isPicked}
              onClick={() => setPicked(choice.id)}
            >
              {choice.text}
              {isPicked && (choice.correct ? <CircleCheck aria-hidden="true" /> : <CircleX aria-hidden="true" />)}
            </button>
          )
        })}
      </div>
      <Feedback correct={answer?.correct} text={answer?.feedback} />
      {answer?.correct && <Button onClick={onDone}>Next question</Button>}
    </>
  )
}

function SpotLine({ onDone }: { onDone: () => void }) {
  const { question, lines, correctLine, feedback } = scenario.spot
  const [line, setLine] = useState<number | null>(null)
  const [submitted, setSubmitted] = useState(false)
  const correct = submitted ? line === correctLine : undefined
  return (
    <form
      className="try-form"
      onSubmit={(event) => {
        event.preventDefault()
        setSubmitted(true)
      }}
    >
      <p className="try-count">Question 2 of 2</p>
      <h3 id="try-spot" ref={focusOnArrival} tabIndex={-1}>
        {question}
      </h3>
      <fieldset aria-labelledby="try-spot" disabled={correct}>
        <SpotBugInput
          lines={lines}
          name="try-line"
          value={line}
          onChange={(next) => {
            setLine(next)
            setSubmitted(false)
          }}
        />
      </fieldset>
      <Feedback correct={correct} text={correct ? feedback.correct : feedback.incorrect} />
      {/* The keys keep these apart. Otherwise the focused button would change under the learner's fingers. */}
      {correct ? (
        <Button key="done" autoFocus onClick={onDone}>
          See what changes for Aling Nena
        </Button>
      ) : (
        <Button key="submit" type="submit" disabled={line === null}>
          Submit answer
        </Button>
      )}
    </form>
  )
}

function Feedback({ correct, text }: { correct: boolean | undefined; text: string | undefined }) {
  return (
    <div role="status">
      {correct !== undefined && (
        <Alert tone={correct ? 'success' : 'error'}>
          <p>
            {!correct && <strong>Not quite. </strong>}
            {text}
          </p>
        </Alert>
      )}
    </div>
  )
}

function Outcome() {
  return (
    <div className="try-outcome">
      <CustomerScreen fixed showChange />
      <div>
        <h3 ref={focusOnArrival} tabIndex={-1}>
          Now Aling Nena knows what to do
        </h3>
        <p>
          You found the problem and the line that hid it. In the full scenario, you also choose what the API returns and
          what she reads.
        </p>
        <ButtonLink to="/register">Create an account to finish the scenario</ButtonLink>
      </div>
    </div>
  )
}
