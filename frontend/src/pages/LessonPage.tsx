import { useParams } from 'react-router'
import { LessonContent } from '../components/LessonContent'
import { BackLink } from '../components/ui/BackLink'
import './LessonPage.css'

export function LessonPage() {
  const id = useParams().id!
  return (
    <div className="lesson-page">
      <title>Lesson | Pagtuon</title>
      <BackLink to="/lessons">All lessons</BackLink>
      <LessonContent key={id} lessonId={id} />
    </div>
  )
}
