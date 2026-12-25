import { useEffect, useRef, useState } from 'react'

const KEY = 'pagtuon.howItWorksDismissed'

/** Storage can be blocked by the browser. The panel then opens on each visit, and can still be closed. */
function wasDismissed() {
  try {
    return localStorage.getItem(KEY) === 'true'
  } catch {
    return false
  }
}

function rememberDismissed() {
  try {
    localStorage.setItem(KEY, 'true')
  } catch {
    // Nothing to do: see wasDismissed.
  }
}

/** Explains scenarios to a new learner. Once dismissed, it shrinks to a link that opens it again. */
export function HowItWorks() {
  const [open, setOpen] = useState(() => !wasDismissed())
  const heading = useRef<HTMLHeadingElement>(null)
  const reopened = useRef(false)

  useEffect(() => {
    if (open && reopened.current) heading.current?.focus()
  }, [open])

  function toggle() {
    if (open) rememberDismissed()
    else reopened.current = true
    setOpen(!open)
  }

  return (
    <section className={open ? 'how-it-works open' : 'how-it-works'} aria-label="How this works">
      {open && (
        <>
          <h2 ref={heading} tabIndex={-1}>
            How this works
          </h2>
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
        </>
      )}
      {/* One button for both states, so that keyboard focus stays on it when the panel closes. */}
      <button type="button" className={open ? undefined : 'link'} onClick={toggle}>
        {open ? 'Got it' : 'How this works'}
      </button>
    </section>
  )
}
