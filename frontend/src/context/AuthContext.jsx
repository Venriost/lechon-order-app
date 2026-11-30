import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api, getToken, setToken, setUnauthorizedHandler } from '../lib/api'

const AuthContext = createContext(null)

const hasRole = (user, role) => !!user?.roles?.some((r) => String(r).replace(/^ROLE_/, '') === role)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(!!getToken())
  const [notice, setNotice] = useState('')

  const clearSession = useCallback((message = '') => {
    setToken(null)
    setUser(null)
    setNotice(message)
  }, [])

  // Any 401 from a protected call ends the session.
  useEffect(() => {
    setUnauthorizedHandler(() => clearSession('Your session has ended. Log in again to continue.'))
  }, [clearSession])

  // Restore the session when the page reloads.
  useEffect(() => {
    if (!getToken()) return
    api.get('/api/users/me')
      .then(setUser)
      .catch(() => clearSession())
      .finally(() => setLoading(false))
  }, [clearSession])

  const login = useCallback(async (email, password) => {
    const { token } = await api.post('/api/auth/login', { email, password }, { auth: false })
    setToken(token)
    try {
      const me = await api.get('/api/users/me')
      setUser(me)
      setNotice('')
      return me
    } catch (e) {
      setToken(null)
      throw e
    }
  }, [])

  const logout = useCallback(async () => {
    try { await api.post('/api/auth/logout') } catch { /* the token is dropped locally either way */ }
    clearSession()
  }, [clearSession])

  const value = useMemo(() => ({
    user, loading, notice, setUser, login, logout, clearSession,
    isAdmin: hasRole(user, 'ADMIN'),
    isCustomer: hasRole(user, 'CUSTOMER'),
  }), [user, loading, notice, login, logout, clearSession])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
