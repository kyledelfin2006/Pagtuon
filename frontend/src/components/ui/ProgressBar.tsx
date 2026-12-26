import './ProgressBar.css'

export function ProgressBar({ value, max, label }: { value: number; max: number; label: string }) {
  return <progress className="progress-bar" value={value} max={max} aria-label={label} />
}
