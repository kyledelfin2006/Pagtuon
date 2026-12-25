import { useEffect, useRef } from 'react'
import type { Conversation } from './conversations'
import { GROUP_ID } from './conversations'

type Props = {
  conversations: Conversation[]
  activeId: string
  onOpen: (id: string) => void
  /** How many lines of each chat the learner has already seen. */
  seen: Record<string, number>
  children?: React.ReactNode
}

export function ChatPanel({ conversations, activeId, onOpen, seen, children }: Props) {
  const active = conversations.find((chat) => chat.id === activeId) ?? conversations[0]!
  const thread = useRef<HTMLDivElement>(null)

  useEffect(() => {
    const list = thread.current
    if (list) list.scrollTop = list.scrollHeight
  }, [active.id, active.lines.length])

  return (
    <section className="chat" aria-label="Chat">
      <nav className="chat-list" aria-label="Conversations">
        <ul>
          {conversations.map((chat) => {
            const unread = chat.id !== active.id && chat.lines.length > (seen[chat.id] ?? 0)
            return (
              <li key={chat.id}>
                <button
                  type="button"
                  aria-current={chat.id === active.id ? 'true' : undefined}
                  onClick={() => onOpen(chat.id)}
                >
                  <Avatar name={chat.name} group={chat.id === GROUP_ID} />
                  <span className="chat-list-text">
                    <span className="chat-list-name">{chat.name}</span>
                    <span className="chat-list-kind">
                      {chat.id === GROUP_ID ? 'Group chat' : 'Personal message'}
                    </span>
                  </span>
                  {unread && (
                    <span className="unread">
                      <span className="visually-hidden">New messages</span>
                    </span>
                  )}
                </button>
              </li>
            )
          })}
        </ul>
      </nav>

      <div className="thread">
        <header>
          <h2>{active.name}</h2>
          <p>{active.id === GROUP_ID ? members(active) : active.role}</p>
        </header>
        {/* role="log" makes screen readers announce new messages as they arrive. */}
        <div
          ref={thread}
          className="messages"
          role="log"
          aria-label={`Messages in ${active.name}`}
          tabIndex={0}
        >
          <ol>
            {active.lines.map((line, index) => (
              <li key={index} className={line.mine ? 'mine' : undefined}>
                {!line.mine && <Avatar name={line.from} />}
                <div>
                  <p className={line.mine ? 'visually-hidden' : 'sender'}>
                    <strong>{line.from}</strong> {line.role && <span>{line.role}</span>}
                  </p>
                  <p className="bubble">{line.text}</p>
                </div>
              </li>
            ))}
          </ol>
        </div>
        {children}
      </div>
    </section>
  )
}

function members(chat: Conversation) {
  return [...new Set(chat.lines.map((line) => line.from))].join(', ')
}

/** Filipino names often start with a title such as Kuya or Ma'am, so the last word gives the initial. */
function Avatar({ name, group = false }: { name: string; group?: boolean }) {
  const initial = name.trim().split(/\s+/).at(-1)?.[0]?.toUpperCase() ?? '?'
  const shade = [...name].reduce((sum, letter) => sum + letter.charCodeAt(0), 0) % 4
  return (
    <span className={group ? 'avatar group' : `avatar shade-${shade}`} aria-hidden="true">
      {group ? '#' : initial}
    </span>
  )
}
