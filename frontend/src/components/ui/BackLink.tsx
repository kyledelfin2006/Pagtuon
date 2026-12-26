import { ChevronLeft } from 'lucide-react'
import { Link } from 'react-router'
import './BackLink.css'

export function BackLink({ to, children }: { to: string; children: string }) {
  return (
    <Link to={to} className="back">
      <ChevronLeft aria-hidden="true" />
      <span>{children}</span>
    </Link>
  )
}
