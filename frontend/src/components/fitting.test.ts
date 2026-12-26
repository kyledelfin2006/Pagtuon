import { expect, test } from 'vitest'
import { fitLine, splitLines } from './fitting'

test.each([
  ['Something went wrong', ['Something', 'went wrong']],
  ['Can make payments safe to retry', ['Can make payments', 'safe to retry']],
  ['Can keep an API working across several servers', ['Can keep an API', 'working across', 'several servers']],
  ['Idempotency', ['Idempotency']],
])('breaks "%s" into even lines', (text, lines) => {
  expect(splitLines(text)).toEqual(lines)
})

test('stretches the letters to fill the line at the preferred size', () => {
  const { stretch, size } = fitLine(4, 6, 20)
  expect(stretch).toBe(93.5)
  expect(size).toBe(20)
})

test('a long line gets smaller once the letters are as narrow as they go', () => {
  expect(fitLine(8, 14, 20)).toEqual({ stretch: 62, size: 12.5 })
})

test('a short word does not grow without limit', () => {
  expect(fitLine(1, 2, 20)).toEqual({ stretch: 125, size: 24 })
})
