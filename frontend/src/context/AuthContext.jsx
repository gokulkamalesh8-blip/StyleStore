// src/context/AuthContext.jsx
import { createContext, useContext, useState, useEffect } from 'react'
import { api } from '../lib/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    async function loadUser() {
      try {
        // Authenticate via HttpOnly stylestore_jwt cookie
        const u = await api('/api/auth/me')
        setUser(u)
      } catch {
        setUser(null)
      } finally {
        setLoading(false)
      }
    }
    loadUser()
  }, [])

  const login = async (email, password) => {
    const res = await api('/api/auth/login', {
      auth: false,
      method: 'POST',
      body: { email, password },
    })
    setUser(res.user)
    return res.user
  }

  const register = async (name, email, password) => {
    const res = await api('/api/auth/register', {
      auth: false,
      method: 'POST',
      body: { name, email, password },
    })
    if (res?.token && res?.user) {
      setUser(res.user)
      return res.user
    }
    return { pendingVerification: true, user: res?.user || null }
  }

  const logout = async () => {
    try {
      await api('/api/auth/logout', { method: 'POST' })
    } catch {}
    setUser(null)
  }

  const refreshUser = async () => {
    try {
      const u = await api('/api/auth/me')
      setUser(u)
      return u
    } catch {
      await logout()
    }
  }

  const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN'

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAdmin,
        login,
        register,
        logout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within an AuthProvider')
  return ctx
}
