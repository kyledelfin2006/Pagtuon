import { User } from 'lucide-react'
import { Link, NavLink } from 'react-router'
import { api } from '../api/client'
import { useLoad } from '../api/useLoad'
import './AppHeader.css'
import { Brand } from './Brand'
import { Initial } from './Initial'
import { Button } from './ui/Button'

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
        <NavLink to="/profile" className="app-header-profile" aria-label="Your profile" title="Your profile">
          {profile ? <Initial name={profile.displayName} /> : <User aria-hidden="true" />}
        </NavLink>
        <Button variant="quiet" onClick={onLogOut}>
          Log out
        </Button>
      </div>
    </header>
  )
}
