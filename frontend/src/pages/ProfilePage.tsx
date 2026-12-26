import { Award, BookOpen, Flag } from 'lucide-react'
import { Link } from 'react-router'
import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import { Initial } from '../components/Initial'
import { LevelBar } from '../components/LevelBar'
import { Badge } from '../components/ui/Badge'
import { Card } from '../components/ui/Card'
import { LoadState } from '../components/ui/LoadState'
import './ProfilePage.css'

export function ProfilePage() {
  const { data, error, reload } = useLoad('profile-page', async () => {
    const [profile, progress, modules] = await Promise.all([api.profile(), api.progress(), api.lessons()])
    const lessons = modules.flatMap((module) => module.lessons)
    return { profile, progress, lessons }
  })
  return (
    <div className="on-ground container profile-page">
      <title>Your profile | Pagtuon</title>
      <h1>Your profile</h1>
      {!data ? (
        <LoadState error={error} onRetry={reload} />
      ) : (
        <>
          <section className="profile-card" aria-label="Account">
            <Initial name={data.profile.displayName} />
            <div>
              <h2>{data.profile.displayName}</h2>
              <p>{data.profile.email}</p>
              <p className="profile-since">
                Member since{' '}
                {new Date(data.profile.createdAt).toLocaleDateString('en', { month: 'long', year: 'numeric' })}
              </p>
              {data.profile.role === 'ADMIN' && <Badge>Admin</Badge>}
            </div>
          </section>
          <section className="profile-learning">
            <h2>Your learning</h2>
            <LevelBar totalXp={data.progress.totalXp} level={data.progress.level} />
            <p>{data.progress.totalXp} XP in total</p>
            <ul>
              <li>
                <Card icon={<Flag />} title="Scenarios completed">
                  <p className="profile-count">{data.progress.completedScenarios.length}</p>
                  <Link to="/progress">See your progress</Link>
                </Card>
              </li>
              <li>
                <Card icon={<BookOpen />} title="Lessons passed">
                  <p className="profile-count">
                    {data.lessons.filter((lesson) => lesson.passed).length} of {data.lessons.length}
                  </p>
                  <Link to="/lessons">Go to lessons</Link>
                </Card>
              </li>
              <li>
                <Card icon={<Award />} title="Skills earned">
                  <p className="profile-count">{data.progress.skills.length}</p>
                  <Link to="/progress">See your skills</Link>
                </Card>
              </li>
            </ul>
          </section>
        </>
      )}
    </div>
  )
}
