import { ChevronRight, CircleCheck } from 'lucide-react'
import { Link } from 'react-router'
import { api } from '../api/client'
import type { LessonModule } from '../api/types'
import { useLoad } from '../api/useLoad'
import { moduleName } from '../components/moduleName'
import { LoadState } from '../components/ui/LoadState'
import '../components/ui/Rows.css'
import './LessonsPage.css'

export function LessonsPage() {
  const { data: modules, error, reload } = useLoad('lessons', api.lessons)
  return (
    <div className="on-ground container lessons-page">
      <title>Lessons | Pagtuon</title>
      <h1>Lessons</h1>
      {!modules ? (
        <LoadState error={error} onRetry={reload} />
      ) : modules.length === 0 ? (
        <p>There are no lessons yet. Come back soon.</p>
      ) : (
        modules.map((module) => <Module key={module.module} {...module} />)
      )}
    </div>
  )
}

function Module({ module, lessons }: LessonModule) {
  const passed = lessons.filter((lesson) => lesson.passed).length
  return (
    <section>
      <div className="lessons-top">
        <h2>{moduleName(module)}</h2>
        <p>
          {passed} of {lessons.length} passed
        </p>
      </div>
      <ol className="rows lesson-list">
        {lessons.map((lesson, index) => (
          <li key={lesson.id}>
            {/* Lessons refer to each other by number. */}
            <span className="lesson-number" aria-hidden="true">
              {index + 1}
            </span>
            <Link to={`/lessons/${lesson.id}`}>{lesson.title}</Link>
            {lesson.passed && (
              <span className="lesson-passed">
                <CircleCheck aria-hidden="true" />
                Passed
              </span>
            )}
            <ChevronRight aria-hidden="true" />
          </li>
        ))}
      </ol>
    </section>
  )
}
