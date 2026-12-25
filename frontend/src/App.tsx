import { useEffect } from 'react'
import { Route, Routes, useLocation, useNavigate } from 'react-router'
import { setSignedOutHandler } from './api/client'
import { Layout } from './components/Layout'
import { AccountPage } from './pages/AccountPage'
import { HomePage } from './pages/HomePage'
import { LessonPage } from './pages/LessonPage'
import { LessonsPage } from './pages/LessonsPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { ProgressPage } from './pages/ProgressPage'
import { ScenarioPage } from './pages/ScenarioPage'

export function App() {
  const navigate = useNavigate()
  const { pathname } = useLocation()

  // Any page that gets "please log in" from the server ends up here, so no page has to check by itself.
  useEffect(() => {
    setSignedOutHandler(() => {
      // Several requests can fail together. Only the first may move the visitor and note where they were.
      if (pathname === '/login' || pathname === '/register') return
      navigate('/login', { replace: true, state: { from: pathname } })
    })
  }, [navigate, pathname])

  return (
    <Routes>
      <Route path="/login" element={<AccountPage key="login" mode="login" />} />
      <Route path="/register" element={<AccountPage key="register" mode="register" />} />
      <Route element={<Layout />}>
        <Route index element={<HomePage />} />
        <Route path="/scenarios/:id" element={<ScenarioPage />} />
        <Route path="/lessons" element={<LessonsPage />} />
        <Route path="/lessons/:id" element={<LessonPage />} />
        <Route path="/progress" element={<ProgressPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
