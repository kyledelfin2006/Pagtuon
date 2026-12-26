import './ChatMessage.css'

type Props = { from: string; role: string; text: string; mine?: boolean }

export function ChatMessage({ from, role, text, mine = false }: Props) {
  return (
    <div className={mine ? 'message mine' : 'message'}>
      {!mine && <Avatar name={from} />}
      <div>
        <p className={mine ? 'visually-hidden' : 'sender'}>
          <strong>{from}</strong> {role && <span>{role}</span>}
        </p>
        <p className="bubble">{text}</p>
      </div>
    </div>
  )
}

/** Filipino names often start with a title such as Kuya or Ma'am, so the last word gives the initial. */
function Avatar({ name }: { name: string }) {
  const initial = name.trim().split(/\s+/).at(-1)?.[0]?.toUpperCase() ?? '?'
  const shade = [...name].reduce((sum, letter) => sum + letter.charCodeAt(0), 0) % 4
  return (
    <span className={`avatar shade-${shade}`} aria-hidden="true">
      {initial}
    </span>
  )
}
