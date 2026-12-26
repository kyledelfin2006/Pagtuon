type Props = {
  number: number
  count: number
  /** How many questions have been answered. */
  answered: number
  /** True while a lesson has to be passed before this question. */
  lessonFirst: boolean
}

export function StepMeter({ number, count, answered, lessonFirst }: Props) {
  return (
    <div className="step-meter">
      <p>
        {lessonFirst ? `Lesson, then question ${number} of ${count}` : `Question ${number} of ${count}`}
      </p>
      <span aria-hidden="true">
        {Array.from({ length: count }, (_, index) => (
          <span key={index} className={index < answered ? 'answered' : index === answered ? 'current' : undefined} />
        ))}
      </span>
    </div>
  )
}
