import { useCallback, useEffect, useRef, useState } from 'react'

type State<T> = { data: T | null; error: string | null }

/** Loads data when the key changes. reload() keeps the old data on screen until the new data arrives. */
export function useLoad<T>(key: string, load: () => Promise<T>) {
  const [state, setState] = useState<State<T>>({ data: null, error: null })
  const loadRef = useRef(load)
  loadRef.current = load
  const latest = useRef(0)

  const reload = useCallback(async () => {
    const call = ++latest.current
    try {
      const data = await loadRef.current()
      if (call === latest.current) setState({ data, error: null })
    } catch (error) {
      if (call === latest.current) setState({ data: null, error: messageOf(error) })
    }
  }, [])

  useEffect(() => {
    setState({ data: null, error: null })
    void reload()
    return () => {
      latest.current++
    }
  }, [key, reload])

  return { ...state, reload }
}

export function messageOf(error: unknown) {
  return error instanceof Error ? error.message : 'Something unexpected happened. Try again.'
}
