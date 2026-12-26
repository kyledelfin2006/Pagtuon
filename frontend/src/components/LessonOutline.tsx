import { ChevronDown } from 'lucide-react'
import { useEffect, useState } from 'react'
import './LessonOutline.css'
import { sectionId, sectionTitles } from './sections'

/**
 * The sections of the lesson. It marks the one being read and opens a closed one when it is chosen.
 * On a narrow screen the list is behind a button.
 */
export function LessonOutline({ markdown }: { markdown: string }) {
  const [essentials, ...others] = sectionTitles(markdown).map((title) => ({ id: sectionId(title), title }))
  const sections = [...(essentials ? [essentials] : []), { id: 'quick-check', title: 'Quick check' }, ...others]
  const ids = sections.map((section) => section.id).join()
  const [current, setCurrent] = useState<string>()
  const [open, setOpen] = useState(false)

  useEffect(() => {
    function mark() {
      // The section being read is the last one whose title has passed the upper third of the window.
      const passed = ids.split(',').filter((id) => {
        const title = document.getElementById(id)
        return title && title.getBoundingClientRect().top < window.innerHeight / 3
      })
      setCurrent(passed.at(-1))
    }
    mark()
    window.addEventListener('scroll', mark, { passive: true })
    return () => window.removeEventListener('scroll', mark)
  }, [ids])

  function choose(id: string) {
    const section = document.getElementById(id)?.closest('details')
    if (section) section.open = true
    setOpen(false)
  }

  return (
    <nav className="outline" aria-label="On this page">
      <button type="button" className="outline-toggle" aria-expanded={open} onClick={() => setOpen(!open)}>
        On this page
        <ChevronDown aria-hidden="true" />
      </button>
      <p className="outline-title">On this page</p>
      <ul className={open ? 'open' : undefined}>
        {sections.map(({ id, title }) => (
          <li key={id}>
            <a href={`#${id}`} aria-current={current === id ? 'location' : undefined} onClick={() => choose(id)}>
              {title}
            </a>
          </li>
        ))}
      </ul>
    </nav>
  )
}
