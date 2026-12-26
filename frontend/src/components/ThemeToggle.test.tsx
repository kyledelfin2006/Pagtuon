import { readFileSync } from 'node:fs'
import { runInThisContext } from 'node:vm'
import { fireEvent, render, screen } from '@testing-library/react'
import { beforeEach, expect, test, vi } from 'vitest'
import { ThemeToggle } from './ThemeToggle'

/** What the page does before the app starts. */
const startPage = () => runInThisContext(readFileSync('public/theme.js', 'utf8'))
const device = (dark: boolean) => vi.stubGlobal('matchMedia', () => ({ matches: dark }))
const theme = () => document.documentElement.dataset.theme

beforeEach(() => {
  localStorage.clear()
  delete document.documentElement.dataset.theme
})

test('a first visit follows the device', () => {
  device(true)
  startPage()
  expect(theme()).toBe('dark')

  device(false)
  startPage()
  expect(theme()).toBe('light')
})

test('the button switches the theme, and the choice beats the device next time', () => {
  device(false)
  startPage()
  render(<ThemeToggle />)
  const button = screen.getByRole('button', { name: 'Dark theme' })
  expect(button.getAttribute('aria-pressed')).toBe('false')

  fireEvent.click(button)
  expect(theme()).toBe('dark')
  expect(button.getAttribute('aria-pressed')).toBe('true')

  delete document.documentElement.dataset.theme
  startPage()
  expect(theme()).toBe('dark')
})
