// src/lib/guestOrderToken.js
import { API_BASE } from './api'

const STORAGE_PREFIX = 'stylestore_guest_order_'

export function saveGuestOrderToken(orderId, token) {
  if (!orderId || !token) return
  try {
    sessionStorage.setItem(`${STORAGE_PREFIX}${orderId}`, String(token))
  } catch {
    // Ignore storage errors (e.g. private browsing / quota)
  }
}

export function getGuestOrderToken(orderId) {
  if (!orderId) return null
  try {
    return sessionStorage.getItem(`${STORAGE_PREFIX}${orderId}`) || null
  } catch {
    return null
  }
}

export async function downloadOrderInvoice(orderId, { isAuthenticated = false } = {}) {
  const headers = {}

  if (!isAuthenticated) {
    const guestToken = getGuestOrderToken(orderId)
    if (!guestToken) {
      throw new Error(
        'Guest access token is unavailable for this order. Please sign in or use the browser session where the order was placed.'
      )
    }
    headers['X-Guest-Token'] = guestToken
  }

  const res = await fetch(`${API_BASE}/api/orders/${orderId}/invoice`, {
    method: 'GET',
    credentials: 'include',
    headers,
  })

  if (!res.ok) {
    if (res.status === 401 || res.status === 403) {
      throw new Error('Not authorized to download this invoice.')
    }
    throw new Error('Unable to download invoice.')
  }

  const blob = await res.blob()
  const url = URL.createObjectURL(blob)
  try {
    const link = document.createElement('a')
    link.href = url
    link.download = `StyleStore-Invoice-${orderId}.pdf`
    document.body.appendChild(link)
    link.click()
    link.remove()
  } finally {
    URL.revokeObjectURL(url)
  }
}
