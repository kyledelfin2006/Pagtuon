import { CircleCheck, CirclePlay, Lock, Trophy } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { api } from '../api/client'
import type { Difficulty, Scenario, ScenarioStatus, ScenarioSummary } from '../api/types'
import { useLoad } from '../api/useLoad'
import { ChatMessage } from '../components/ChatMessage'
import { LevelBar } from '../components/LevelBar'
import { Badge } from '../components/ui/Badge'
import { ButtonLink } from '../components/ui/Button'
import { LoadState } from '../components/ui/LoadState'
import { ProgressBar } from '../components/ui/ProgressBar'
import '../components/ui/Rows.css'
import './HomePage.css'

const DIFFICULTY: Record<Difficulty, string> = {
  beginner: 'Beginner',
  intermediate: 'Intermediate',
  advanced: 'Advanced',
}

const STATUS: Record<ScenarioStatus, { icon: ReactNode; label: string }> = {
  done: { icon: <CircleCheck />, label: 'Done' },
  open: { icon: <CirclePlay />, label: 'Up next' },
  locked: { icon: <Lock />, label: 'Locked' },
}

/** The dashboard: what to do next, and every scenario. */
export function HomePage() {
  const { data, error, reload } = useLoad('home', async () => {
    const [track, progress] = await Promise.all([api.track(), api.progress()])
    const next = track.scenarios.find((scenario) => scenario.status === 'open')
    // Only shows how far the learner is, so the dashboard also works without it.
    const details = next ? await api.scenario(next.id).catch(() => null) : null
    return { scenarios: track.scenarios, progress, next, details }
  })

  return (
    <div className="on-ground container dashboard">
      <title>Dashboard | Pagtuon</title>
      <div className="dashboard-top">
        <h1>Dashboard</h1>
        {data && <LevelBar totalXp={data.progress.totalXp} level={data.progress.level} />}
      </div>
      {!data ? (
        <LoadState error={error} onRetry={reload} />
      ) : data.scenarios.length === 0 ? (
        <p>There are no scenarios yet. Come back soon.</p>
      ) : (
        <>
          {data.next ? <NextScenario scenario={data.next} details={data.details} /> : <AllDone />}
          <AllScenarios scenarios={data.scenarios} />
        </>
      )}
    </div>
  )
}

function NextScenario({ scenario, details }: { scenario: ScenarioSummary; details: Scenario | null }) {
  const lessonFirst = details !== null && details.requiredLessonId !== null
  const started = details !== null && (details.stepNumber > 1 || lessonFirst || details.revealedHints.length > 0)
  return (
    <section className="next" aria-labelledby="next-title">
      <div className="next-title">
        <h2 id="next-title">{scenario.title}</h2>
        <Badge>{DIFFICULTY[scenario.difficulty]}</Badge>
      </div>
      <ChatMessage {...scenario.opening} />
      <div className="next-action">
        <div>
          <p>
            {started
              ? `${lessonFirst ? 'Lesson, then question' : 'Question'} ${details.stepNumber} of ${details.stepCount}`
              : `${details ? `${details.stepCount} questions, up` : 'Up'} to ${scenario.xp} XP`}
          </p>
          {started && (
            <ProgressBar value={details.stepNumber - 1} max={details.stepCount} label={`Questions answered in ${scenario.title}`} />
          )}
        </div>
        <ButtonLink to={`/scenarios/${scenario.id}`}>
          {started ? 'Continue' : 'Start'}
          <span className="visually-hidden">: {scenario.title}</span>
        </ButtonLink>
      </div>
    </section>
  )
}

function AllDone() {
  return (
    <section className="next all-done" aria-labelledby="next-title">
      <Trophy aria-hidden="true" />
      <h2 id="next-title">You finished every scenario</h2>
      <p>Practise any of them again, or look back at the skills you earned.</p>
      <ButtonLink to="/progress">See your progress</ButtonLink>
    </section>
  )
}

function AllScenarios({ scenarios }: { scenarios: ScenarioSummary[] }) {
  const done = scenarios.filter((scenario) => scenario.status === 'done').length
  return (
    <section aria-labelledby="all-title">
      <div className="all-top">
        <h2 id="all-title">All scenarios</h2>
        <p>
          {done} of {scenarios.length} done
        </p>
      </div>
      {scenarios.some((scenario) => scenario.status === 'locked') && <p>Finish a scenario to unlock the one after it.</p>}
      <ol className="rows scenario-list">
        {scenarios.map(({ id, title, difficulty, status }) => (
          <li key={id} className={status}>
            <span className="status" aria-hidden="true">
              {STATUS[status].icon}
            </span>
            <span className="scenario-name">
              {title}
              <span className="visually-hidden">, {STATUS[status].label}</span>
            </span>
            <Badge>{DIFFICULTY[difficulty]}</Badge>
            {status === 'done' && (
              <Link to={`/scenarios/${id}`}>
                Practise again<span className="visually-hidden">: {title}</span>
              </Link>
            )}
          </li>
        ))}
      </ol>
    </section>
  )
}
