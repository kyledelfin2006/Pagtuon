import { Link } from 'react-router'
import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import { Waiting } from '../components/Layout'
import { moduleName } from '../components/moduleName'

export function LessonsPage() {
  const { data: modules, error, reload } = useLoad('lessons', api.lessons)
  if (!modules) return <Waiting error={error} onRetry={reload} />
  return (
    <div className="page narrow">
      <title>Lessons | Pagtuon</title>
      <h1>Lessons</h1>
      {modules.map(({ module, lessons }) => (
        <section key={module} className="module">
          <h2>{moduleName(module)}</h2>
          <ol>
            {lessons.map((lesson) => (
              <li key={lesson.id}>
                <Link to={`/lessons/${lesson.id}`}>{lesson.title}</Link>
                {lesson.passed && <span className="passed">Passed</span>}
              </li>
            ))}
          </ol>
        </section>
      ))}
    </div>
  )
}
