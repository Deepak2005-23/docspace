import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api, tokenStore } from './api.js'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (tokenStore.get() ? tokenStore.getUser() : null))

  useEffect(() => {
    const onLogout = () => setUser(null)
    window.addEventListener('docspace:logout', onLogout)
    return () => window.removeEventListener('docspace:logout', onLogout)
  }, [])

  const finish = useCallback((res) => {
    tokenStore.set(res.token, res.user)
    setUser(res.user)
  }, [])

  const value = useMemo(
    () => ({
      user,
      login: async (email, password) => finish(await api.login(email, password)),
      register: async (name, email, password) => finish(await api.register(name, email, password)),
      logout: () => {
        tokenStore.clear()
        setUser(null)
      },
    }),
    [user, finish],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
