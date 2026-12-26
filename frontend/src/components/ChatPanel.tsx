import { useEffect, useRef } from 'react'
import { ChatMessage } from './ChatMessage'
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
      <nav className="chat-tabs" aria-label="Conversations">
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
                  {chat.id === GROUP_ID ? 'Group chat' : chat.name}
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

      {/* role="log" makes screen readers announce new messages as they arrive. */}
      <div ref={thread} className="messages" role="log" aria-label={`Messages in ${active.name}`} tabIndex={0}>
        <ol>
          {active.lines.map((line, index) => (
            <li key={index}>
              <ChatMessage {...line} />
            </li>
          ))}
        </ol>
      </div>
      {children}
    </section>
  )
}
