import { Link, useParams } from 'react-router'
import { LessonContent } from '../components/LessonContent'

export function LessonPage() {
  const id = useParams().id!
  return (
    <div className="page narrow">
      <title>Lesson | Pagtuon</title>
      <p>
        <Link to="/lessons">All lessons</Link>
      </p>
      <LessonContent key={id} lessonId={id} />
    </div>
  )
}
