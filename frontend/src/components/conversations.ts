import type { Hint, Message } from '../api/types'

export type ChatLine = { from: string; role: string; text: string; mine: boolean }
export type Conversation = { id: string; name: string; role: string | null; lines: ChatLine[] }

export const GROUP_ID = 'group'

export function directId(person: string) {
  return 'direct:' + person
}

/**
 * Sorts everything said in a scenario into chats, like a company messenger: the group chat first, then one
 * personal chat for each character who has written to the learner. Hints arrive as personal messages.
 */
export function toConversations(title: string, messages: Message[], hints: Hint[]): Conversation[] {
  const roles = new Map(messages.map((message) => [message.from, message.role]))
  const group: Conversation = { id: GROUP_ID, name: title, role: null, lines: [] }
  const direct = new Map<string, Conversation>()

  function chatWith(person: string) {
    const existing = direct.get(person)
    if (existing) return existing
    const created: Conversation = {
      id: directId(person),
      name: person,
      role: roles.get(person) ?? null,
      lines: [],
    }
    direct.set(person, created)
    return created
  }

  for (const { from, role, text, channel } of messages) {
    const chat = channel === 'direct' ? chatWith(from) : group
    chat.lines.push({ from, role, text, mine: false })
  }
  for (const { from, text } of hints) {
    const role = roles.get(from) ?? ''
    chatWith(from).lines.push(
      { from: 'You', role: '', text: 'Can you give me a hint?', mine: true },
      { from, role, text, mine: false },
    )
  }
  return [group, ...direct.values()]
}
