import { Link } from 'react-router'
import { api } from '../api/client'
import type { Difficulty, ScenarioSummary } from '../api/types'
import { useLoad } from '../api/useLoad'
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
      <h1>Backend scenarios</h1>
      <LevelBar totalXp={data.progress.totalXp} level={data.progress.level} />
      <ol className="scenario-list">
        {data.scenarios.map((scenario) => (
          <li key={scenario.id} className={scenario.status}>
            <ScenarioRow scenario={scenario} />
          </li>
        ))}
      </ol>
    </div>
  )
}

function ScenarioRow({ scenario }: { scenario: ScenarioSummary }) {
  const text = (
    <>
      <span className="scenario-title">
        {scenario.title} <span className="scenario-difficulty">{DIFFICULTY[scenario.difficulty]}</span>
      </span>
      <span className="scenario-skill">{scenario.skill}</span>
      <span className="scenario-status">
        {scenario.status === 'open' && `Open, up to ${scenario.xp} XP`}
        {scenario.status === 'done' && 'Done, play again for practice'}
        {scenario.status === 'locked' && 'Locked, finish the one before it first'}
      </span>
    </>
  )
  return scenario.status === 'locked' ? (
    <div className="scenario-row">{text}</div>
  ) : (
    <Link className="scenario-row" to={`/scenarios/${scenario.id}`}>
      {text}
    </Link>
  )
}
