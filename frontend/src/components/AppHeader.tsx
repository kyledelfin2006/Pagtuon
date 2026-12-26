import { LogOut, User } from 'lucide-react'
import { Link, NavLink } from 'react-router'
import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import './AppHeader.css'
import { Brand } from './Brand'
import { Initial } from './Initial'
import { ThemeToggle } from './ThemeToggle'

/** The header for people who are logged in. */
export function AppHeader({ onLogOut }: { onLogOut: () => void }) {
  // Only for the initial on the profile link, which shows an icon until or unless it arrives.
  const { data: profile } = useLoad('profile', api.profile)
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
        <div className="app-header-controls">
          <ThemeToggle />
          <NavLink to="/profile" className="icon-button app-header-profile" aria-label="Your profile" title="Your profile">
            {profile ? <Initial name={profile.displayName} /> : <User aria-hidden="true" />}
          </NavLink>
          <button type="button" className="icon-button" aria-label="Log out" title="Log out" onClick={onLogOut}>
            <LogOut aria-hidden="true" />
          </button>
        </div>
      </div>
    </header>
  )
}
