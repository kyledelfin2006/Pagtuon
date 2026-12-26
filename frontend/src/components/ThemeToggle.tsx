import { Moon, Sun } from 'lucide-react'
import { useState } from 'react'
import './ui/IconButton.css'

/** Switches between light and dark. public/theme.js chose the theme that the page started with. */
export function ThemeToggle() {
  const [dark, setDark] = useState(() => document.documentElement.dataset.theme === 'dark')

  function toggle() {
    const theme = dark ? 'light' : 'dark'
    document.documentElement.dataset.theme = theme
    try {
      localStorage.setItem('theme', theme)
    } catch {
      // Storage is blocked, so the choice lasts until the page is reloaded.
    }
    setDark(!dark)
  }

  const Icon = dark ? Sun : Moon
  return (
    <button
      type="button"
      className="icon-button"
      aria-label="Dark theme"
      aria-pressed={dark}
      title={dark ? 'Switch to light theme' : 'Switch to dark theme'}
      onClick={toggle}
    >
      <Icon aria-hidden="true" />
    </button>
  )
}
