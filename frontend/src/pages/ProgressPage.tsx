import { Award, Flag } from 'lucide-react'
import { Link } from 'react-router'
import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import { LevelBar } from '../components/LevelBar'
import { ButtonLink } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { LoadState } from '../components/ui/LoadState'
import '../components/ui/Rows.css'
import './ProgressPage.css'

export function ProgressPage() {
  const { data, error, reload } = useLoad('progress', async () => {
    const [progress, track] = await Promise.all([api.progress(), api.track()])
    return { progress, next: track.scenarios.find((scenario) => scenario.status === 'open') }
  })
  return (
    <div className="on-ground container progress-page">
      <title>Progress | Pagtuon</title>
      <div className="progress-top">
        <h1>Your progress</h1>
        {data && <LevelBar totalXp={data.progress.totalXp} level={data.progress.level} />}
      </div>
      {!data ? (
        <LoadState error={error} onRetry={reload} />
      ) : (
        <>
          <section>
            <h2>What you can do</h2>
            <ul className="skills">
              {data.progress.skills.map((skill) => (
                <li key={skill}>
                  <Card icon={<Award />} title={skill} />
                </li>
              ))}
              {data.next && (
                <li>
                  <Card icon={<Flag />} title={data.progress.skills.length === 0 ? 'Your first skill' : 'Your next skill'}>
                    <p>
                      Finish <strong>{data.next.title}</strong> to earn it.
                    </p>
                    <div className="skill-action">
                      <ButtonLink to="/scenarios">Go to dashboard</ButtonLink>
                    </div>
                  </Card>
                </li>
              )}
            </ul>
          </section>
          {data.progress.completedScenarios.length > 0 && (
            <section>
              <h2>Completed scenarios</h2>
              <ul className="rows completed">
                {data.progress.completedScenarios.map((scenario) => (
                  <li key={scenario.id}>
                    <Link to={`/scenarios/${scenario.id}`}>{scenario.title}</Link>
                    <span>{new Date(scenario.completedAt).toLocaleDateString()}</span>
                    <strong>{scenario.xpEarned} XP</strong>
                  </li>
                ))}
              </ul>
            </section>
          )}
        </>
      )}
    </div>
  )
}
