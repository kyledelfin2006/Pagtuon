import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import './LessonContent.css'
import { Markdown } from './Markdown'
import { QuickCheck } from './QuickCheck'
import { Alert } from './ui/Alert'
import { LoadState } from './ui/LoadState'

/**
 * A lesson with its quick check. Used on the lesson page and in the middle of a scenario.
 * The first section is enough for the quick check, so the others come after it and open on request.
 */
export function LessonContent({ lessonId, onPassed }: { lessonId: string; onPassed?: () => void }) {
  const { data: lesson, error, reload } = useLoad(lessonId, () => api.lesson(lessonId))
  if (!lesson) return <LoadState error={error} onRetry={reload} />
  return (
    <article className="lesson">
      <p>
        <a href="#quick-check">Go to the quick check</a>
      </p>
      <Markdown text={lesson.markdown} part="essentials" />
      {lesson.passed && <Alert tone="success">You have already passed this quick check.</Alert>}
      <QuickCheck lesson={lesson} onContinue={onPassed} />
      <section className="lesson-more" aria-labelledby="lesson-more">
        <h2 id="lesson-more">The rest of the lesson</h2>
        <Markdown text={lesson.markdown} part="details" />
      </section>
    </article>
  )
}
