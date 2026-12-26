import { FittedText } from './FittedText'
import { splitLines } from './fitting'

/** A painted board with a skill on it. */
export function SkillBoard({ skill }: { skill: string }) {
  return (
    <div className="board">
      <p className="lettering">
        <FittedText lines={splitLines(skill)} />
      </p>
    </div>
  )
}
