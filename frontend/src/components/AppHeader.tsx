import { Link, NavLink } from 'react-router'
import './AppHeader.css'
import { Brand } from './Brand'
import { Button } from './ui/Button'

/** The header for people who are logged in. */
export function AppHeader({ onLogOut }: { onLogOut: () => void }) {
  return (
    <header className="app-header">
      <div className="container">
        <Link to="/scenarios" className="app-header-brand">
          <Brand />
        </Link>
        <nav aria-label="Main">
          <NavLink to="/scenarios">Dashboard</NavLink>
          <NavLink to="/lessons">Lessons</NavLink>
          <NavLink to="/progress">Progress</NavLink>
        </nav>
        <Button variant="quiet" onClick={onLogOut}>
          Log out
        </Button>
      </div>
    </header>
  )
}
