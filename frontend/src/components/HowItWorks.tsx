import { CircleQuestionMark } from 'lucide-react'
import { useRef } from 'react'
import './HowItWorks.css'
import { Button } from './ui/Button'

/** Explains scenarios to whoever asks. The browser keeps focus inside the dialog and returns it afterwards. */
export function HowItWorks() {
  const dialog = useRef<HTMLDialogElement>(null)
  return (
    <>
      <button type="button" className="help-button" aria-label="How this works" onClick={() => dialog.current?.showModal()}>
        <CircleQuestionMark aria-hidden="true" />
      </button>
      <dialog ref={dialog} className="help" aria-labelledby="help-title">
        <h2 id="help-title">How this works</h2>
        <ul>
          <li>
            <strong>Your role.</strong> You’re a developer at a company. The people in the chat are your coworkers and
            customers.
          </li>
          <li>
            <strong>The screen.</strong> The chat gives you context. Use the evidence to answer the task.
          </li>
          <li>
            <strong>Lessons.</strong> A scenario can pause for a lesson. Read its essentials and pass the quick check to go on.
          </li>
          <li>
            <strong>XP.</strong> Hints can cost XP, and the button shows the price. Replays earn no XP.
          </li>
        </ul>
        <Button onClick={() => dialog.current?.close()}>Got it</Button>
      </dialog>
    </>
  )
}
