import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { api } from '../api/client'
import type { LessonModule } from '../api/types'
import { useLoad } from '../api/useLoad'
import { LessonContent } from '../components/LessonContent'
import { moduleName } from '../components/moduleName'
import { BackLink } from '../components/ui/BackLink'
import './LessonPage.css'

export function LessonPage() {
  const id = useParams().id!
  // Only for finding the way around, so the lesson is shown without it if it cannot be loaded.
  const { data: modules } = useLoad('lessons', api.lessons)
  const place = placeOf(modules, id)
  return (
    <div className="on-ground container lesson-page">
      <title>Lesson | Pagtuon</title>
      <div className="lesson-top">
        <BackLink to="/lessons">All lessons</BackLink>
        {place && (
          <p>
            {moduleName(place.module)}, lesson {place.number} of {place.total}
          </p>
        )}
      </div>
      <LessonContent key={id} lessonId={id} outline />
      {place && (place.previous || place.next) && (
        <nav className="lesson-pager" aria-label="Other lessons">
          {place.previous && (
            <Link to={`/lessons/${place.previous.id}`}>
              <ChevronLeft aria-hidden="true" />
              <span>
                <small>Previous lesson</small>
                {place.previous.title}
              </span>
            </Link>
          )}
          {place.next && (
            <Link to={`/lessons/${place.next.id}`} className="lesson-next">
              <span>
                <small>Next lesson</small>
                {place.next.title}
              </span>
              <ChevronRight aria-hidden="true" />
            </Link>
          )}
        </nav>
      )}
    </div>
  )
}

/** Where a lesson stands in its module, and its neighbours there. */
function placeOf(modules: LessonModule[] | null, id: string) {
  for (const { module, lessons } of modules ?? []) {
    const index = lessons.findIndex((lesson) => lesson.id === id)
    if (index >= 0) {
      return { module, number: index + 1, total: lessons.length, previous: lessons[index - 1], next: lessons[index + 1] }
    }
  }
  return null
}
