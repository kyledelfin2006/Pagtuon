import { globSync, readFileSync } from 'node:fs'
import { expect, test } from 'vitest'

const files = globSync('src/**/*.css').filter((file) => !/[\\/]tokens\.css$/.test(file))

test('only the tokens hold raw colours, sizes and distances', () => {
  const raw = files.flatMap((file) =>
    readFileSync(file, 'utf8')
      .replace(/\/\*[\s\S]*?\*\//g, (comment) => comment.replace(/[^\n]/g, ''))
      .split('\n')
      .map((line, index) => ({ line, place: `${file}:${index + 1} ${line.trim()}` }))
      // Media queries can't read custom properties.
      .filter(({ line }) => !line.trim().startsWith('@media'))
      .filter(({ line }) => /#[\da-f]{3,8}\b|\b(rgb|hsl|oklch)a?\(|\d(px|rem|em|ch)\b/i.test(line))
      .map(({ place }) => place),
  )

  expect(files.length).toBeGreaterThan(0)
  expect(raw).toEqual([])
})

test('every token that is used exists', () => {
  const defined = new Set(readFileSync('src/styles/tokens.css', 'utf8').match(/--[\w-]+(?=:)/g))
  const used = files.flatMap((file) => [...readFileSync(file, 'utf8').matchAll(/var\((--[\w-]+)/g)].map((match) => match[1]!))

  expect(used.filter((name) => !defined.has(name))).toEqual([])
})

test('the dark theme gives every colour a value', () => {
  const [light, dark] = readFileSync('src/styles/tokens.css', 'utf8').split(":root[data-theme='dark']")
  const colours = (css: string) => css.match(/--color-[\w-]+(?=:)/g)?.sort()

  expect(colours(dark!)).toEqual(colours(light!))
})
