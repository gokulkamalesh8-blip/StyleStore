// src/context/WishlistContext.jsx
import { createContext, useContext, useState, useEffect, useCallback } from 'react'
import { api } from '../lib/api'
import { useAuth } from './AuthContext'

const WishlistContext = createContext(null)
const LOCAL_STORAGE_KEY = 'stylestore_guest_wishlist'

export function WishlistProvider({ children }) {
  const { user } = useAuth()
  const [ids, setIds] = useState(() => {
    try {
      const stored = localStorage.getItem(LOCAL_STORAGE_KEY)
      return stored ? JSON.parse(stored) : []
    } catch {
      return []
    }
  })
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(false)

  // Sync wishlist from server when signed in
  const loadServerWishlist = useCallback(async () => {
    if (!user) return
    try {
      setLoading(true)
      const serverIds = await api('/api/me/wishlist/ids')
      setIds(serverIds || [])
      const serverProducts = await api('/api/me/wishlist')
      setItems(serverProducts || [])
    } catch (err) {
      console.warn('Failed to load server wishlist:', err)
    } finally {
      setLoading(false)
    }
  }, [user])

  // On sign-in, merge guest wishlist into account
  useEffect(() => {
    let active = true
    const syncWishlist = async () => {
      if (user) {
        let guestIds
        try {
          const stored = localStorage.getItem(LOCAL_STORAGE_KEY)
          guestIds = stored ? JSON.parse(stored) : []
        } catch {
          guestIds = []
        }
        if (guestIds && guestIds.length > 0) {
          try {
            const mergedIds = await api('/api/me/wishlist/merge', {
              method: 'POST',
              body: { productIds: guestIds },
            })
            if (!active) return
            setIds(mergedIds)
            localStorage.removeItem(LOCAL_STORAGE_KEY)
            const prods = await api('/api/me/wishlist')
            if (active) setItems(prods || [])
          } catch (err) {
            console.warn('Wishlist merge error:', err)
          }
        } else {
          await loadServerWishlist()
        }
      } else {
        // Guest: load from localStorage
        try {
          const stored = localStorage.getItem(LOCAL_STORAGE_KEY)
          if (active) setIds(stored ? JSON.parse(stored) : [])
        } catch {
          if (active) setIds([])
        }
      }
    }
    syncWishlist()
    return () => {
      active = false
    }
  }, [user, loadServerWishlist])

  // Update localStorage for guests
  useEffect(() => {
    if (!user) {
      try {
        localStorage.setItem(LOCAL_STORAGE_KEY, JSON.stringify(ids))
      } catch {}
    }
  }, [ids, user])

  const has = productId => ids.includes(Number(productId))

  const toggle = async productId => {
    const pId = Number(productId)
    const exists = ids.includes(pId)

    if (exists) {
      setIds(prev => prev.filter(id => id !== pId))
      setItems(prev => prev.filter(item => item.id !== pId))
      if (user) {
        try {
          await api(`/api/me/wishlist/${pId}`, { method: 'DELETE' })
        } catch (err) {
          console.warn('Failed to remove from server wishlist:', err)
        }
      }
    } else {
      setIds(prev => [...prev, pId])
      if (user) {
        try {
          await api(`/api/me/wishlist/${pId}`, { method: 'PUT' })
          const updated = await api('/api/me/wishlist')
          setItems(updated || [])
        } catch (err) {
          console.warn('Failed to add to server wishlist:', err)
        }
      }
    }
  }

  const refreshWishlist = () => {
    if (user) loadServerWishlist()
  }

  return (
    <WishlistContext.Provider
      value={{
        ids,
        items,
        count: ids.length,
        loading,
        has,
        toggle,
        refreshWishlist,
      }}
    >
      {children}
    </WishlistContext.Provider>
  )
}

export function useWishlist() {
  const ctx = useContext(WishlistContext)
  if (!ctx) throw new Error('useWishlist must be used within a WishlistProvider')
  return ctx
}
