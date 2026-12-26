import { useEffect, useMemo, useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import { api } from '../api/client'
import type { Answer, AnswerResult } from '../api/types'
import { messageOf, useLoad } from '../api/useLoad'
import { ChatPanel } from '../components/ChatPanel'
import { directId, GROUP_ID, toConversations } from '../components/conversations'
import { EvidencePanel } from '../components/EvidencePanel'
import { HowItWorks } from '../components/HowItWorks'
import { ErrorMessage, Waiting } from '../components/Layout'
import { LessonContent } from '../components/LessonContent'
import { StepForm } from '../components/StepForm'
import { StepMeter } from '../components/StepMeter'

export function ScenarioPage() {
  const id = useParams().id!
  return <ScenarioPlayer key={id} id={id} />
}

function ScenarioPlayer({ id }: { id: string }) {
  const { data: scenario, error: loadError, reload } = useLoad(id, () => api.scenario(id))
  const [result, setResult] = useState<AnswerResult | null>(null)
  const [busy, setBusy] = useState<'answer' | 'hint' | 'next' | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [openChat, setOpenChat] = useState(GROUP_ID)
  const [seen, setSeen] = useState<Record<string, number>>({})
  const taskArea = useRef<HTMLDivElement>(null)

  const conversations = useMemo(
    () => (scenario ? toConversations(scenario.title, scenario.messages, scenario.revealedHints) : []),
    [scenario],
  )
  const openLines = conversations.find((chat) => chat.id === openChat)?.lines.length ?? 0
  useEffect(() => {
    setSeen((before) => ({ ...before, [openChat]: openLines }))
  }, [openChat, openLines])

  if (!scenario) return <Waiting error={loadError} onRetry={reload} />
  const step = scenario.currentStep

  /** Runs one request at a time and shows its error next to the task. */
  async function run(kind: 'answer' | 'hint' | 'next', action: () => Promise<void>) {
    if (busy) return
    setBusy(kind)
    setError(null)
    try {
      await action()
    } catch (failure) {
      setError(messageOf(failure))
      setResult(null)
      // The page may be behind, for example when the step was answered in another tab.
      await reload()
    } finally {
      setBusy(null)
    }
  }

  const submit = (answer: Answer) =>
    run('answer', async () => {
      const graded = await api.answer(id, step!.id, answer)
      setResult(graded)
      // After a wrong answer the server may start suggesting a hint. After a right one, the finished step
      // stays on screen until the learner has read the feedback and continues.
      if (!graded.correct) await reload()
    })

  const askForHint = () =>
    run('hint', async () => {
      const hint = await api.hint(id, step!.id)
      await reload()
      setOpenChat(directId(hint.from))
    })

  const goOn = () =>
    run('next', async () => {
      await reload()
      setResult(null)
      taskArea.current?.focus()
    })

  const finished = result?.correct === true && result.xpEarned !== null
  const hintButton = step?.nextHint && !result?.correct && (
    <button type="button" className="hint-button" disabled={busy !== null} onClick={askForHint}>
      <span>{busy === 'hint' ? 'Sending…' : `Ask ${step.nextHint.from} for a hint`}</span>{' '}
      <span className="cost">{step.nextHint.cost === 0 ? 'Free' : `Costs ${step.nextHint.cost} XP`}</span>
    </button>
  )

  return (
    <div className="scenario">
      <title>{`${scenario.title} | Pagtuon`}</title>
      <header className="scenario-bar">
        <h1>{scenario.title}</h1>
        <StepMeter
          number={scenario.stepNumber}
          count={scenario.stepCount}
          answered={scenario.stepNumber - (result?.correct ? 0 : 1)}
          lessonFirst={scenario.requiredLessonId !== null}
        />
      </header>
      <HowItWorks />
      <ChatPanel conversations={conversations} activeId={openChat} onOpen={setOpenChat} seen={seen}>
        {hintButton && <div className="composer">{hintButton}</div>}
      </ChatPanel>

      <div className="task" ref={taskArea} tabIndex={-1} aria-label="Your task" role="region">
        <EvidencePanel evidence={scenario.evidence} />
        <div className="task-body">
          {step && (
            <StepForm
              key={step.id}
              step={step}
              busy={busy === 'answer'}
              disabled={busy !== null || result?.correct === true}
              onSubmit={submit}
            />
          )}

          <div role="status">
            {result && (
              <p className={result.correct ? 'feedback right' : 'feedback wrong'}>
                <strong>{result.correct ? 'Correct.' : 'Not quite.'}</strong> {result.feedback}
              </p>
            )}
            {step?.suggestHint && step.nextHint && !result?.correct && (
              <p className="suggestion">
                Stuck? {step.nextHint.from} can help. Use the button under the chat to ask for a hint.
              </p>
            )}
          </div>

          {error && <ErrorMessage message={error} />}

          {result?.correct && !finished && (
            <button type="button" autoFocus disabled={busy !== null} onClick={goOn}>
              Continue
            </button>
          )}
          {finished && <Finished xp={result.xpEarned!} skill={scenario.skill} />}
          {scenario.requiredLessonId && !result && (
            <>
              <p className="lesson-intro">Read “The essentials” and pass the quick check to go on. The rest of the lesson goes deeper.</p>
              <LessonContent lessonId={scenario.requiredLessonId} onPassed={goOn} />
            </>
          )}
        </div>
      </div>
    </div>
  )
}

function Finished({ xp, skill }: { xp: number; skill: string }) {
  const heading = useRef<HTMLHeadingElement>(null)
  useEffect(() => heading.current?.focus(), [])
  return (
    <section className="finished">
      <h2 ref={heading} tabIndex={-1}>
        {xp > 0 ? `Scenario complete. You earned ${xp} XP.` : 'Replay complete.'}
      </h2>
      <p>{xp > 0 ? `New skill: ${skill}` : 'Replays are for practice and earn no XP.'}</p>
      <p className="finished-links">
        <Link className="button" to="/scenarios">
          Back to scenarios
        </Link>
        <Link to="/progress">See your progress</Link>
      </p>
    </section>
  )
}
