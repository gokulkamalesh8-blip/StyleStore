// src/context/CartContext.jsx
import { createContext, useContext, useState, useEffect, useCallback } from 'react'
import { api } from '../lib/api'
import { useAuth } from './AuthContext'

const CartContext = createContext(null)
const GUEST_CART_KEY = 'stylestore_guest_cart'
const LEGACY_KEYS = ['stylestore_cart', 'cart']

export function CartProvider({ children }) {
  const { user } = useAuth()
  const [cart, setCart] = useState({
    items: [],
    itemCount: 0,
    subtotal: 0,
    hasIssues: false,
  })
  const [notices, setNotices] = useState([])
  const [loading, setLoading] = useState(false)

  // Load cart from server
  const loadServerCart = useCallback(async () => {
    if (!user) return
    try {
      setLoading(true)
      const res = await api('/api/me/cart')
      setCart({
        items: res.items || [],
        itemCount: res.itemCount || 0,
        subtotal: Number(res.subtotal || 0),
        hasIssues: res.hasIssues || false,
      })
    } catch (err) {
      console.warn('Failed to load server cart:', err)
    } finally {
      setLoading(false)
    }
  }, [user])

  // Read guest cart from localStorage (with legacy migration)
  const getGuestCartItems = () => {
    try {
      const stored = localStorage.getItem(GUEST_CART_KEY)
      if (stored) return JSON.parse(stored)

      // Check legacy keys
      for (const k of LEGACY_KEYS) {
        const legacy = localStorage.getItem(k)
        if (legacy) {
          const parsed = JSON.parse(legacy)
          localStorage.removeItem(k)
          localStorage.setItem(GUEST_CART_KEY, JSON.stringify(parsed))
          return parsed
        }
      }
    } catch {}
    return []
  }

  const saveGuestCartItems = rawItems => {
    try {
      localStorage.setItem(GUEST_CART_KEY, JSON.stringify(rawItems))
    } catch {}
    computeGuestCartState(rawItems)
  }

  const computeGuestCartState = rawItems => {
    let count = 0
    let subtotal = 0
    const formatted = rawItems.map((item, idx) => {
      const qty = item.quantity || 1
      const price = Number(item.price || item.unitPrice || 0)
      const lineTotal = price * qty
      count += qty
      subtotal += lineTotal
      return {
        id: item.id || `guest_${idx}_${Date.now()}`,
        productId: item.productId || item.product?.id || item.id,
        productName: item.productName || item.product?.name || item.name,
        imageUrl: item.imageUrl || item.product?.imageUrl || item.image,
        size: item.size || 'M',
        colour: item.colour || item.color || 'Default',
        quantity: qty,
        unitPrice: price,
        lineTotal,
        available: true,
        issue: null,
      }
    })

    setCart({
      items: formatted,
      itemCount: count,
      subtotal,
      hasIssues: false,
    })
  }

  // Sync on auth change
  useEffect(() => {
    let active = true
    const syncCart = async () => {
      if (user) {
        const guestItems = getGuestCartItems()
        if (guestItems && guestItems.length > 0) {
          // Merge guest cart to server
          const mergePayload = guestItems.map(i => ({
            productId: i.productId || i.product?.id || i.id,
            size: i.size || 'M',
            colour: i.colour || i.color || 'Default',
            quantity: i.quantity || 1,
          }))

          try {
            const res = await api('/api/me/cart/merge', {
              method: 'POST',
              body: { items: mergePayload },
            })
            if (!active) return
            setCart({
              items: res.cart.items || [],
              itemCount: res.cart.itemCount || 0,
              subtotal: Number(res.cart.subtotal || 0),
              hasIssues: res.cart.hasIssues || false,
            })
            if (res.notices && res.notices.length > 0) {
              setNotices(res.notices)
            }
            localStorage.removeItem(GUEST_CART_KEY)
          } catch (err) {
            console.warn('Cart merge error:', err)
            if (active) await loadServerCart()
          }
        } else {
          await loadServerCart()
        }
      } else {
        // Guest
        const items = getGuestCartItems()
        if (active) computeGuestCartState(items)
      }
    }
    syncCart()
    return () => {
      active = false
    }
  }, [user, loadServerCart])

  // Window focus listener for cross-device sync (within ~15s)
  useEffect(() => {
    if (!user) return
    const handleFocus = () => {
      loadServerCart()
    }
    window.addEventListener('focus', handleFocus)
    return () => window.removeEventListener('focus', handleFocus)
  }, [user, loadServerCart])

  const add = async ({ product, size, colour, quantity = 1 }) => {
    const pId = product.id
    const s = size || (product.availableSizes && product.availableSizes[0]) || 'M'
    const c = colour || (product.availableColors && product.availableColors[0]) || 'Default'

    if (user) {
      const res = await api('/api/me/cart/items', {
        method: 'POST',
        body: {
          productId: pId,
          size: s,
          colour: c,
          quantity,
        },
      })
      setCart({
        items: res.items || [],
        itemCount: res.itemCount || 0,
        subtotal: Number(res.subtotal || 0),
        hasIssues: res.hasIssues || false,
      })
      return res
    } else {
      // Guest add
      const current = getGuestCartItems()
      const existingIdx = current.findIndex(
        i =>
          (i.productId || i.product?.id || i.id) === pId &&
          (i.size || 'M') === s &&
          (i.colour || i.color || 'Default') === c
      )

      if (existingIdx >= 0) {
        current[existingIdx].quantity = (current[existingIdx].quantity || 1) + quantity
      } else {
        current.push({
          id: `guest_${Date.now()}`,
          productId: pId,
          productName: product.name,
          imageUrl: product.imageUrl,
          size: s,
          colour: c,
          price: product.price,
          unitPrice: product.price,
          quantity,
        })
      }
      saveGuestCartItems(current)
    }
  }

  const updateQuantity = async (itemId, newQty) => {
    if (user) {
      const res = await api(`/api/me/cart/items/${itemId}`, {
        method: 'PUT',
        body: { quantity: newQty },
      })
      setCart({
        items: res.items || [],
        itemCount: res.itemCount || 0,
        subtotal: Number(res.subtotal || 0),
        hasIssues: res.hasIssues || false,
      })
    } else {
      let current = getGuestCartItems()
      if (newQty <= 0) {
        current = current.filter(i => i.id !== itemId)
      } else {
        const item = current.find(i => i.id === itemId)
        if (item) item.quantity = newQty
      }
      saveGuestCartItems(current)
    }
  }

  const remove = async itemId => {
    if (user) {
      const res = await api(`/api/me/cart/items/${itemId}`, {
        method: 'DELETE',
      })
      setCart({
        items: res.items || [],
        itemCount: res.itemCount || 0,
        subtotal: Number(res.subtotal || 0),
        hasIssues: res.hasIssues || false,
      })
    } else {
      const current = getGuestCartItems().filter(i => i.id !== itemId)
      saveGuestCartItems(current)
    }
  }

  const clear = async () => {
    if (user) {
      try {
        await api('/api/me/cart', { method: 'DELETE' })
      } catch {}
    }
    localStorage.removeItem(GUEST_CART_KEY)
    setCart({
      items: [],
      itemCount: 0,
      subtotal: 0,
      hasIssues: false,
    })
  }

  const dismissNotice = index => {
    setNotices(prev => prev.filter((_, i) => i !== index))
  }

  return (
    <CartContext.Provider
      value={{
        cart,
        items: cart.items,
        itemCount: cart.itemCount,
        subtotal: cart.subtotal,
        hasIssues: cart.hasIssues,
        notices,
        loading,
        add,
        updateQuantity,
        remove,
        clear,
        dismissNotice,
        refreshCart: loadServerCart,
      }}
    >
      {children}
    </CartContext.Provider>
  )
}

export function useCart() {
  const ctx = useContext(CartContext)
  if (!ctx) throw new Error('useCart must be used within a CartProvider')
  return ctx
}
