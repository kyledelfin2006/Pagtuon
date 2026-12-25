import { expect, test } from 'vitest'
import type { Message } from '../api/types'
import { toConversations } from './conversations'

const messages: Message[] = [
  { from: 'Aling Nena', role: 'Customer', text: 'It failed', channel: 'group' },
  { from: 'Kuya Migs', role: 'Senior Developer', text: 'Check the logs', channel: 'group' },
  { from: 'Sir Ramon', role: 'CEO', text: 'Between us', channel: 'direct' },
]

test('group messages share one chat and direct messages get a chat per person', () => {
  const chats = toConversations('Payments', messages, [])

  expect(chats.map((chat) => chat.name)).toEqual(['Payments', 'Sir Ramon'])
  expect(chats[0]!.lines.map((line) => line.text)).toEqual(['It failed', 'Check the logs'])
  expect(chats[1]).toMatchObject({ role: 'CEO', lines: [{ text: 'Between us', mine: false }] })
})

test('hints become a personal exchange with the character who gives them', () => {
  const hint = { stepId: 's', level: 1, from: 'Kuya Migs', text: 'Look closer', cost: 10 }
  const chats = toConversations('Payments', messages, [hint, { ...hint, level: 2, text: 'Closer still' }])

  const migs = chats.find((chat) => chat.name === 'Kuya Migs')!
  expect(migs.role).toBe('Senior Developer')
  expect(migs.lines.map((line) => [line.from, line.mine])).toEqual([
    ['You', true],
    ['Kuya Migs', false],
    ['You', true],
    ['Kuya Migs', false],
  ])
  expect(migs.lines.at(-1)!.text).toBe('Closer still')
})
