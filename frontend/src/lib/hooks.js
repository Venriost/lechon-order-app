import { useCallback, useEffect, useState } from 'react'

// Loads data when `deps` change. `reload()` runs the request again.
export function useFetch(fn, deps) {
  const [state, setState] = useState({ data: null, loading: true, error: null })
  const [tick, setTick] = useState(0)

  useEffect(() => {
    let alive = true
    setState((s) => ({ ...s, loading: true, error: null }))
    fn()
      .then((data) => alive && setState({ data, loading: false, error: null }))
      .catch((error) => alive && setState((s) => ({ ...s, loading: false, error })))
    return () => { alive = false }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick])

  const reload = useCallback(() => setTick((t) => t + 1), [])
  return { ...state, reload }
}

// Wraps an async action with a busy flag and an error message.
export function useAction() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  const run = useCallback(async (fn) => {
    setBusy(true)
    setError(null)
    try {
      return await fn()
    } catch (e) {
      setError(e)
      return undefined
    } finally {
      setBusy(false)
    }
  }, [])

  return { busy, error, run, clearError: () => setError(null) }
}

// If the current page becomes empty (for example after deleting its last item), go to the last page that has items.
export function usePageClamp(data, page, setPage) {
  useEffect(() => {
    if (data && data.content.length === 0 && page > 0) setPage(Math.max(0, data.totalPages - 1))
  }, [data, page, setPage])
}
