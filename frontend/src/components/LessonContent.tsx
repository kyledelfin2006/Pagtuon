import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import { Waiting } from './Layout'
import { Markdown } from './Markdown'
import { QuickCheck } from './QuickCheck'

/** A lesson with its quick check. Used on the lesson page and in the middle of a scenario. */
export function LessonContent({ lessonId, onPassed }: { lessonId: string; onPassed?: () => void }) {
  const { data: lesson, error, reload } = useLoad(lessonId, () => api.lesson(lessonId))
  if (!lesson) return <Waiting error={error} onRetry={reload} />
  return (
    <article className="lesson">
      <p>
        <a href="#quick-check">Go to the quick check</a>
      </p>
      <Markdown text={lesson.markdown} />
      {lesson.passed && <p className="feedback right">You have already passed this quick check.</p>}
      <QuickCheck lesson={lesson} onContinue={onPassed} />
    </article>
  )
}
