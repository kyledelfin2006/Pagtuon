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
