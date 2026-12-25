import { Link } from 'react-router'
import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import { LevelBar } from '../components/LevelBar'
import { Waiting } from '../components/Layout'

export function ProgressPage() {
  const { data: progress, error, reload } = useLoad('progress', api.progress)
  if (!progress) return <Waiting error={error} onRetry={reload} />
  return (
    <div className="page">
      <title>Progress | Pagtuon</title>
      <h1>Your progress</h1>
      <LevelBar totalXp={progress.totalXp} level={progress.level} />
      {progress.completedScenarios.length === 0 ? (
        <p>
          Finish a scenario to earn XP and your first skill. <Link to="/">Go to scenarios</Link>
        </p>
      ) : (
        <>
          <h2>Skills</h2>
          <ul className="skills">
            {progress.skills.map((skill) => (
              <li key={skill}>{skill}</li>
            ))}
          </ul>
          <h2>Completed scenarios</h2>
          <ul className="completed">
            {progress.completedScenarios.map((scenario) => (
              <li key={scenario.id}>
                <Link to={`/scenarios/${scenario.id}`}>{scenario.title}</Link>
                <span>{new Date(scenario.completedAt).toLocaleDateString()}</span>
                <span className="xp">{scenario.xpEarned} XP</span>
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
