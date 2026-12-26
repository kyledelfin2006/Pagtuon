import { Trophy } from 'lucide-react'
import { useEffect, useMemo, useRef, useState } from 'react'
import { useParams } from 'react-router'
import { api } from '../api/client'
import type { Answer, AnswerResult } from '../api/types'
import { messageOf, useLoad } from '../api/useLoad'
import { ChatPanel } from '../components/ChatPanel'
import { directId, GROUP_ID, toConversations } from '../components/conversations'
import { EvidencePanel } from '../components/EvidencePanel'
import { HowItWorks } from '../components/HowItWorks'
import { LessonContent } from '../components/LessonContent'
import { StepForm } from '../components/StepForm'
import { StepMeter } from '../components/StepMeter'
import { Alert } from '../components/ui/Alert'
import { BackLink } from '../components/ui/BackLink'
import { Button, ButtonLink } from '../components/ui/Button'
import { LoadState } from '../components/ui/LoadState'
import { Tabs } from '../components/ui/Tabs'
import './ScenarioPage.css'

/** Small screens show one of these at a time. Larger ones show all three. */
type View = 'chat' | 'evidence' | 'task'

const VIEWS: { id: View; label: string }[] = [
  { id: 'chat', label: 'Chat' },
  { id: 'evidence', label: 'Evidence' },
  { id: 'task', label: 'Task' },
]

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
  const [chosenView, setChosenView] = useState<View | null>(null)
  const taskArea = useRef<HTMLDivElement>(null)
  const workArea = useRef<HTMLDivElement>(null)
  const results = useRef<HTMLDivElement>(null)

  const conversations = useMemo(
    () => (scenario ? toConversations(scenario.title, scenario.messages, scenario.revealedHints) : []),
    [scenario],
  )
  const openLines = conversations.find((chat) => chat.id === openChat)?.lines.length ?? 0
  useEffect(() => {
    setSeen((before) => ({ ...before, [openChat]: openLines }))
  }, [openChat, openLines])

  // On a small screen the feedback could appear below the fold.
  useEffect(() => {
    if (result) results.current?.scrollIntoView?.({ block: 'nearest' })
  }, [result])

  if (!scenario) {
    return (
      <div className="on-ground container dashboard">
        <LoadState error={loadError} onRetry={reload} />
      </div>
    )
  }
  const step = scenario.currentStep
  // A new scenario starts with the story. After that, the task is what the learner came back for.
  const view = chosenView ?? (scenario.stepNumber === 1 ? 'chat' : 'task')

  function openView(next: View) {
    setChosenView(next)
    scrollToTop()
  }

  function scrollToTop() {
    document.documentElement.scrollTop = 0
    if (workArea.current) workArea.current.scrollTop = 0
  }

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
      setChosenView('chat')
    })

  const goOn = () =>
    run('next', async () => {
      await reload()
      setResult(null)
      setChosenView('task')
      taskArea.current?.focus({ preventScroll: true })
      scrollToTop()
    })

  const finished = result?.correct === true && result.xpEarned !== null
  const feedback = (
    <div ref={results} className="results" role="status">
      {result && (
        <Alert tone={result.correct ? 'success' : 'error'}>
          <strong>{result.correct ? 'Correct.' : 'Not quite.'}</strong> {result.feedback}
        </Alert>
      )}
      {step?.suggestHint && step.nextHint && !result?.correct && (
        <div className="hint-suggestion">
          <p>Stuck? {step.nextHint.from} can help. Ask for a hint under the chat.</p>
          <div className="to-chat">
            <Button variant="secondary" onClick={() => openView('chat')}>
              Open the chat
            </Button>
          </div>
        </div>
      )}
    </div>
  )

  return (
    <div className="on-ground scenario" data-view={view}>
      <title>{`${scenario.title} | Pagtuon`}</title>
      <header className="scenario-bar">
        <BackLink to="/scenarios">Dashboard</BackLink>
        <h1>{scenario.title}</h1>
        <StepMeter
          number={scenario.stepNumber}
          count={scenario.stepCount}
          answered={scenario.stepNumber - (result?.correct ? 0 : 1)}
          lessonFirst={scenario.requiredLessonId !== null}
        />
        <HowItWorks />
      </header>
      <div className="view-switch">
        <Tabs label="Parts of the scenario" tabs={VIEWS} active={view} onOpen={openView} />
      </div>

      <ChatPanel conversations={conversations} activeId={openChat} onOpen={setOpenChat} seen={seen}>
        {step?.nextHint && !result?.correct && (
          <div className="composer">
            <Button variant="secondary" disabled={busy !== null} onClick={askForHint}>
              <span>{busy === 'hint' ? 'Sending…' : `Ask ${step.nextHint.from} for a hint`}</span>{' '}
              <span className="cost">{step.nextHint.cost === 0 ? 'Free' : `Costs ${step.nextHint.cost} XP`}</span>
            </Button>
          </div>
        )}
      </ChatPanel>

      <div className="work" ref={workArea}>
        <EvidencePanel evidence={scenario.evidence} />
        <div className="task panel" ref={taskArea} tabIndex={-1} aria-label="Your task" role="region">
          <div role="alert">{error && <Alert tone="error">{error}</Alert>}</div>
          {step && (
            <StepForm
              key={step.id}
              step={step}
              busy={busy === 'answer'}
              disabled={busy !== null || result?.correct === true}
              onSubmit={submit}
              next={
                finished ? null : result?.correct ? (
                  // The key makes this a new button instead of the submit button with new text, so that it takes the focus.
                  <Button key="continue" autoFocus onClick={goOn}>
                    Continue
                  </Button>
                ) : undefined
              }
            >
              {feedback}
            </StepForm>
          )}
          {finished && <Finished xp={result.xpEarned!} skill={scenario.skill} />}
          {scenario.requiredLessonId && !result && (
            <div className="task-lesson">
              <p>
                <strong>Read “The essentials” and pass the quick check to go on. The rest of the lesson goes deeper.</strong>
              </p>
              <LessonContent lessonId={scenario.requiredLessonId} onPassed={goOn} />
            </div>
          )}
        </div>
      </div>
      <div className="to-task">
        <Button onClick={() => openView('task')}>Go to the task</Button>
      </div>
    </div>
  )
}

function Finished({ xp, skill }: { xp: number; skill: string }) {
  const heading = useRef<HTMLHeadingElement>(null)
  useEffect(() => heading.current?.focus(), [])
  return (
    <section className="finished">
      <Trophy aria-hidden="true" />
      <h2 ref={heading} tabIndex={-1}>
        {xp > 0 ? `Scenario complete. You earned ${xp} XP.` : 'Replay complete.'}
      </h2>
      <p>{xp > 0 ? `New skill: ${skill}` : 'Replays are for practice and earn no XP.'}</p>
      <div className="finished-links">
        <ButtonLink to="/scenarios">Back to dashboard</ButtonLink>
        <ButtonLink variant="secondary" to="/progress">
          See your progress
        </ButtonLink>
      </div>
    </section>
  )
}
