const XP_PER_LEVEL = 300

export function LevelBar({ totalXp, level }: { totalXp: number; level: number }) {
  const intoLevel = totalXp % XP_PER_LEVEL
  return (
    <div className="level">
      <p>
        <strong>Level {level}</strong>
        <span>{totalXp} XP</span>
      </p>
      <progress max={XP_PER_LEVEL} value={intoLevel} aria-label={`Progress to level ${level + 1}`} />
      <p className="note">
        {XP_PER_LEVEL - intoLevel} XP to level {level + 1}
      </p>
    </div>
  )
}
