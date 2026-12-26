import { Link } from 'react-router'
import { api } from '../api/client'
import type { Difficulty, ScenarioSummary } from '../api/types'
import { useLoad } from '../api/useLoad'
import { ChatMessage } from '../components/ChatMessage'
import { FittedText } from '../components/FittedText'
import { splitLines } from '../components/fitting'
import { LevelBar } from '../components/LevelBar'
import { Waiting } from '../components/Layout'

const DIFFICULTY: Record<Difficulty, string> = {
  beginner: 'Beginner',
  intermediate: 'Intermediate',
  advanced: 'Advanced',
}

export function HomePage() {
  const { data, error, reload } = useLoad('home', async () => {
    const [track, progress] = await Promise.all([api.track(), api.progress()])
    return { scenarios: track.scenarios, progress }
  })
  if (!data) return <Waiting error={error} onRetry={reload} />

  return (
    <div className="page">
      <title>Scenarios | Pagtuon</title>
      <div className="page-top">
        <h1>Backend scenarios</h1>
        <LevelBar totalXp={data.progress.totalXp} level={data.progress.level} />
      </div>
      <ol className="route">
        {data.scenarios.map((scenario, index) => (
          <li key={scenario.id} className={scenario.status}>
            {scenario.status === 'open' ? (
              <OpenStop scenario={scenario} />
            ) : (
              <Stop scenario={scenario} previous={data.scenarios[index - 1]} />
            )}
          </li>
        ))}
      </ol>
    </div>
  )
}

function OpenStop({ scenario }: { scenario: ScenarioSummary }) {
  return (
    <>
      <div className="board">
        <div className="open-stop">
          <h2 className="lettering">
            <FittedText lines={splitLines(scenario.title)} />
          </h2>
          <div>
            <ChatMessage {...scenario.opening} />
            <p className="open-stop-action">
              <Link className="button" to={`/scenarios/${scenario.id}`}>
                Open scenario<span className="visually-hidden">: {scenario.title}</span>
              </Link>
              <span>
                <strong>{DIFFICULTY[scenario.difficulty]}</strong>, up to {scenario.xp} XP
              </span>
            </p>
          </div>
        </div>
      </div>
      <p>
        Skill you’ll earn: <strong>{scenario.skill}</strong>
      </p>
    </>
  )
}

function Stop({ scenario, previous }: { scenario: ScenarioSummary; previous?: ScenarioSummary }) {
  const done = scenario.status === 'done'
  return (
    <>
      <div className="stop-title">
        <h2>{done ? <Link to={`/scenarios/${scenario.id}`}>{scenario.title}</Link> : scenario.title}</h2>
        <span className="difficulty">{DIFFICULTY[scenario.difficulty]}</span>
      </div>
      <p>
        {scenario.skill}. {done ? 'Done, play again for practice.' : `Unlocks after ${previous?.title}.`}
      </p>
    </>
  )
}
