import './LevelBar.css'
import { ProgressBar } from './ui/ProgressBar'

const XP_PER_LEVEL = 300

export function LevelBar({ totalXp, level }: { totalXp: number; level: number }) {
  const intoLevel = totalXp % XP_PER_LEVEL
  return (
    <div className="level">
      <p>
        <strong>Level {level}</strong>
        <span>
          {XP_PER_LEVEL - intoLevel} XP to level {level + 1}
        </span>
      </p>
      <ProgressBar value={intoLevel} max={XP_PER_LEVEL} label={`Progress to level ${level + 1}`} />
    </div>
  )
}
