import { useEffect } from 'react'
import { useNavigate } from 'react-router'
import { api } from './client'

/** Sends someone who is still logged in straight to work. Any error means there is nobody to send there. */
export function useSkipWhenLoggedIn(check = true) {
  const navigate = useNavigate()
  useEffect(() => {
    if (!check) return
    let mounted = true
    api.progress().then(
      () => mounted && navigate('/scenarios', { replace: true }),
      () => {},
    )
    return () => {
      mounted = false
    }
  }, [check, navigate])
}
