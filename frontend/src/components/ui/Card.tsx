import type { ReactNode } from 'react'
import './Card.css'

/** Holds things that belong together. The icon is decoration, so the title must make sense without it. */
export function Card({ icon, title, children }: { icon: ReactNode; title: string; children?: ReactNode }) {
  return (
    <div className="card">
      <span className="card-icon" aria-hidden="true">
        {icon}
      </span>
      <h3>{title}</h3>
      {children}
    </div>
  )
}
