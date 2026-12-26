import { Link } from 'react-router'
import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import { SkillBoard } from '../components/Board'
import { LevelBar } from '../components/LevelBar'
import { Waiting } from '../components/Layout'

export function ProgressPage() {
  const { data, error, reload } = useLoad('progress', async () => {
    const [progress, track] = await Promise.all([api.progress(), api.track()])
    return { progress, next: track.scenarios.find((scenario) => scenario.status === 'open') }
  })
  if (!data) return <Waiting error={error} onRetry={reload} />
  const { progress, next } = data
  return (
    <div className="page">
      <title>Progress | Pagtuon</title>
      <div className="page-top">
        <h1>Your progress</h1>
        <LevelBar totalXp={progress.totalXp} level={progress.level} />
      </div>
      <h2>What you can do</h2>
      <ul className="skills">
        {progress.skills.map((skill) => (
          <li key={skill}>
            <SkillBoard skill={skill} />
          </li>
        ))}
        {next && (
          <li className="next-skill">
            <p>
              Finish <strong>{next.title}</strong> to add your {progress.skills.length === 0 ? 'first' : 'next'} skill.
            </p>
            <Link className="button secondary" to="/scenarios">
              Go to scenarios
            </Link>
          </li>
        )}
      </ul>
      {progress.completedScenarios.length > 0 && (
        <>
          <h2>Completed scenarios</h2>
          <ul className="completed">
            {progress.completedScenarios.map((scenario) => (
              <li key={scenario.id}>
                <Link to={`/scenarios/${scenario.id}`}>{scenario.title}</Link>
                <span>{new Date(scenario.completedAt).toLocaleDateString()}</span>
                <strong>{scenario.xpEarned} XP</strong>
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
