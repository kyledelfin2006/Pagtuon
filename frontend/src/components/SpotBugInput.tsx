type Props = {
  lines: string[]
  name: string
  value: number | null
  onChange: (line: number) => void
}

/** Line numbers start at 1, as in an editor and in the API. */
export function SpotBugInput({ lines, name, value, onChange }: Props) {
  return (
    <div className="code-lines">
      {lines.map((text, index) => {
        const line = index + 1
        return (
          <label key={line}>
            <input
              type="radio"
              name={name}
              value={line}
              checked={value === line}
              onChange={() => onChange(line)}
              aria-label={`Line ${line}: ${text.trim()}`}
            />
            <span className="line-number" aria-hidden="true">
              {line}
            </span>
            <code>{text}</code>
          </label>
        )
      })}
    </div>
  )
}
