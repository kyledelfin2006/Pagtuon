import { useEffect, useRef } from 'react'
import { ChatMessage } from './ChatMessage'
import './ChatPanel.css'
import type { Conversation } from './conversations'
import { GROUP_ID } from './conversations'
import { Tabs } from './ui/Tabs'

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
  const lastLine = useRef<HTMLLIElement>(null)

  // Hints arrive at the end of a personal chat. The group chat is read from the start.
  useEffect(() => {
    if (active.id !== GROUP_ID) lastLine.current?.scrollIntoView?.({ block: 'nearest' })
  }, [active.id, active.lines.length])

  const tabs = conversations.map((chat) => {
    const unread = chat.id !== active.id && chat.lines.length > (seen[chat.id] ?? 0)
    return {
      id: chat.id,
      label: (
        <>
          {chat.id === GROUP_ID ? 'Group chat' : chat.name}
          {unread && (
            <span className="unread">
              <span className="visually-hidden">New messages</span>
            </span>
          )}
        </>
      ),
    }
  })

  return (
    <section className="chat panel" aria-label="Chat">
      <Tabs label="Conversations" tabs={tabs} active={active.id} onOpen={onOpen} />
      {/* role="log" makes screen readers announce new messages as they arrive. The key starts each chat at the top. */}
      <div key={active.id} className="messages" role="log" aria-label={`Messages in ${active.name}`} tabIndex={0}>
        <ol>
          {active.lines.map((line, index) => (
            <li key={index} ref={index === active.lines.length - 1 ? lastLine : undefined}>
              <ChatMessage {...line} />
            </li>
          ))}
        </ol>
      </div>
      {children}
    </section>
  )
}
