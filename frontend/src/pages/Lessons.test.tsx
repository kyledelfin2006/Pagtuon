import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { expect, test, vi } from 'vitest'
import { api, ApiError } from '../api/client'
import { LessonPage } from './LessonPage'
import { LessonsPage } from './LessonsPage'

function open(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/lessons" element={<LessonsPage />} />
        <Route path="/lessons/:id" element={<LessonPage />} />
      </Routes>
    </MemoryRouter>,
  )
}

const modules = [
  {
    module: 'rest-apis',
    lessons: [
      { id: 'l1', title: 'Resources', passed: true },
      { id: 'l2', title: 'Codes', passed: false },
    ],
  },
]

test('lists the lessons and shows which are passed', async () => {
  vi.spyOn(api, 'lessons').mockResolvedValue(modules)
  open('/lessons')

  expect(await screen.findByText('1 of 2 passed')).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Codes' })).toHaveAttribute('href', '/lessons/l2')
  const rows = screen.getAllByRole('listitem')
  expect(rows[0]).toHaveTextContent('Passed')
  expect(rows[1]).not.toHaveTextContent('Passed')
})

test('the list says when there are no lessons, and can try again after an error', async () => {
  vi.spyOn(api, 'lessons').mockRejectedValueOnce(new ApiError(0, 'OFFLINE', 'Pagtuon cannot be reached.')).mockResolvedValue([])
  open('/lessons')

  expect(await screen.findByRole('alert')).toHaveTextContent('Pagtuon cannot be reached.')
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
  expect(await screen.findByText(/There are no lessons yet/)).toBeInTheDocument()
})

test('the quick check comes right after the essentials and leads back to the list', async () => {
  vi.spyOn(api, 'lessons').mockResolvedValue(modules)
  vi.spyOn(api, 'lesson').mockResolvedValue({
    id: 'l2',
    module: 'rest-apis',
    title: 'Codes',
    markdown: '# Codes\n\n## The essentials\n\nRead this.\n\n## History\n\nLong ago.',
    quickCheck: [{ id: 'q1', question: 'Which?', choices: ['A', 'B'] }],
    passed: false,
  })
  vi.spyOn(api, 'quiz').mockResolvedValue({ passed: true, wrongQuestionIds: [], explanations: { q1: 'B is right.' } })
  open('/lessons/l2')

  await screen.findByText('Read this.')
  expect(screen.getAllByRole('heading').map((heading) => heading.textContent)).toEqual([
    'Codes',
    'The essentials',
    'Quick check',
    'The rest of the lesson',
    'History',
  ])

  await userEvent.click(screen.getByRole('radio', { name: 'B' }))
  await userEvent.click(screen.getByRole('button', { name: 'Check answers' }))
  expect(await screen.findByText('B is right.')).toBeInTheDocument()
  await userEvent.click(screen.getByRole('link', { name: 'Back to all lessons' }))
  expect(await screen.findByRole('heading', { name: 'Lessons' })).toBeInTheDocument()
})
