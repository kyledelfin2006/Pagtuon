import type { ReactNode } from 'react'
import './Tabs.css'

type Props<Id extends string> = {
  label: string
  tabs: { id: Id; label: ReactNode }[]
  active: Id
  onOpen: (id: Id) => void
}

/** Switches between views of the same thing. Plain buttons, so every tab can be reached with the Tab key. */
export function Tabs<Id extends string>({ label, tabs, active, onOpen }: Props<Id>) {
  return (
    <div className="tabs" role="group" aria-label={label}>
      {tabs.map((tab) => (
        <button key={tab.id} type="button" aria-pressed={tab.id === active} onClick={() => onOpen(tab.id)}>
          {tab.label}
        </button>
      ))}
    </div>
  )
}
