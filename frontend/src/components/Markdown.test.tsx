import { render, screen } from '@testing-library/react'
import { expect, test } from 'vitest'
import { Markdown } from './Markdown'

test('renders headings, lists and code', () => {
  render(<Markdown text={'# Title\n\n- one\n\n```json\n{ "code": "X" }\n```'} />)

  expect(screen.getByRole('heading', { name: 'Title' })).toBeInTheDocument()
  expect(screen.getByRole('listitem')).toHaveTextContent('one')
  expect(screen.getByText('{ "code": "X" }')).toBeInTheDocument()
})

test('renders tables', () => {
  render(<Markdown text={'| Code | Meaning |\n|---|---|\n| 404 | Not found |'} />)

  expect(screen.getByRole('columnheader', { name: 'Code' })).toBeInTheDocument()
  expect(screen.getByRole('cell', { name: 'Not found' })).toBeInTheDocument()
})

const lesson = '# Title\n\n## The essentials\n\nSee [the rule][rule].\n\n## More\n\n```\n## not a title\n```\n\n## Last\n\nEnd\n\n[rule]: https://example.com/rule'

test('the essentials end before the second section and keep their links', () => {
  render(<Markdown text={lesson} part="essentials" />)

  expect(screen.getAllByRole('heading').map((title) => title.textContent)).toEqual(['Title', 'The essentials'])
  expect(screen.getByRole('link', { name: 'the rule' })).toHaveAttribute('href', 'https://example.com/rule')
})

test('the other sections are closed until someone opens them', () => {
  const { container } = render(<Markdown text={lesson} part="details" />)

  const sections = [...container.querySelectorAll('details')]
  expect(sections.map((section) => section.querySelector('summary')?.textContent)).toEqual(['More', 'Last'])
  expect(sections.every((section) => !section.open)).toBe(true)
  expect(sections[0]).toHaveTextContent('## not a title')
  expect(container).not.toHaveTextContent('The essentials')
})

test.each([
  '<script>window.hacked = true</script>',
  '<img src=x onerror="window.hacked = true">',
  '<svg onload="window.hacked = true"></svg>',
  '<iframe src="https://example.com"></iframe>',
  '[click](javascript:window.hacked=true)',
  '![x](javascript:window.hacked=true)',
  '[click](data:text/html,<script>window.hacked=true</script>)',
])('makes %s harmless', (attack) => {
  const { container } = render(<Markdown text={`before\n\n${attack}\n\nafter`} />)

  expect(container.querySelector('script, svg, iframe, [onerror], [onload]')).toBeNull()
  expect(container.innerHTML).not.toMatch(/javascript:|data:/)
  expect(window).not.toHaveProperty('hacked')
  expect(container).toHaveTextContent('after')
})
