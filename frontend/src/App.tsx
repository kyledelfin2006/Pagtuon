import { useEffect } from 'react'
import { Route, Routes, useLocation, useNavigate } from 'react-router'
import { setSignedOutHandler } from './api/client'
import { Layout } from './components/Layout'
import { AccountPage } from './pages/AccountPage'
import { HomePage } from './pages/HomePage'
import { LandingPage } from './pages/LandingPage'
import { LessonPage } from './pages/LessonPage'
import { LessonsPage } from './pages/LessonsPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { ProfilePage } from './pages/ProfilePage'
import { ProgressPage } from './pages/ProgressPage'
import { ScenarioPage } from './pages/ScenarioPage'

/** These pages work without an account, so they never send the visitor to log in. */
const PUBLIC_PAGES = ['/', '/login', '/register']

export function App() {
  const navigate = useNavigate()
  const { pathname } = useLocation()

  // Any page that gets "please log in" from the server ends up here, so no page has to check by itself.
  useEffect(() => {
    setSignedOutHandler(() => {
      // Several requests can fail together. Only the first may move the visitor and note where they were.
      if (PUBLIC_PAGES.includes(pathname)) return
      navigate('/login', { replace: true, state: { from: pathname } })
    })
  }, [navigate, pathname])

  return (
    <Routes>
      <Route index element={<LandingPage />} />
      <Route path="/login" element={<AccountPage key="login" mode="login" />} />
      <Route path="/register" element={<AccountPage key="register" mode="register" />} />
      <Route element={<Layout />}>
        <Route path="/scenarios" element={<HomePage />} />
        <Route path="/scenarios/:id" element={<ScenarioPage />} />
        <Route path="/lessons" element={<LessonsPage />} />
        <Route path="/lessons/:id" element={<LessonPage />} />
        <Route path="/progress" element={<ProgressPage />} />
        <Route path="/profile" element={<ProfilePage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
