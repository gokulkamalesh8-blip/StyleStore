// src/lib/api.js
export const API_BASE =
  import.meta.env.VITE_API_URL !== undefined
    ? import.meta.env.VITE_API_URL
    : import.meta.env.DEV
      ? 'http://localhost:8080'
      : ''

// JWT is stored in an HttpOnly cookie managed by the server (XSS-safe).
// These helpers remain as no-op shims for backward compatibility.
export function getAuthToken() {
  return null
}

export function setAuthToken() {
  // No-op: HttpOnly cookie is set/cleared by /api/auth/login and /api/auth/logout
}

export function getCsrfTokenFromCookie() {
  if (typeof document === 'undefined' || !document.cookie) {
    return null
  }
  const cookies = document.cookie.split(';')
  for (const cookie of cookies) {
    const [rawName, ...rest] = cookie.split('=')
    if (rawName && rawName.trim() === 'XSRF-TOKEN') {
      const value = rest.join('=').trim()
      return value ? decodeURIComponent(value) : null
    }
  }
  return null
}

const MUTATING_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])

let csrfBootstrapPromise = null

async function ensureCsrfToken() {
  const existing = getCsrfTokenFromCookie()
  if (existing) {
    return existing
  }
  if (!csrfBootstrapPromise) {
    csrfBootstrapPromise = fetch(`${API_BASE}/api/auth/csrf`, {
      method: 'GET',
      credentials: 'include',
    })
      .then(res => {
        if (!res.ok) {
          throw new Error('Failed to initialize CSRF token')
        }
      })
      .finally(() => {
        csrfBootstrapPromise = null
      })
  }
  await csrfBootstrapPromise
  return getCsrfTokenFromCookie()
}

export async function api(endpoint, options = {}) {
  const { headers = {}, body, ...customConfig } = options
  delete customConfig.auth

  const method = (options.method || (body ? 'POST' : 'GET')).toUpperCase()
  const config = {
    method,
    credentials: 'include', // Send HttpOnly JWT cookie on every request
    headers: {
      'Content-Type': 'application/json',
      ...headers,
    },
    ...customConfig,
  }

  if (body && typeof body === 'object' && !(body instanceof FormData)) {
    config.body = JSON.stringify(body)
  } else if (body instanceof FormData) {
    delete config.headers['Content-Type']
    config.body = body
  }

  const url = endpoint.startsWith('http') ? endpoint : `${API_BASE}${endpoint}`
  const isCsrfEndpoint = endpoint === '/api/auth/csrf' || url.endsWith('/api/auth/csrf')

  if (MUTATING_METHODS.has(method) && !isCsrfEndpoint) {
    await ensureCsrfToken()
    const csrfToken = getCsrfTokenFromCookie()
    if (csrfToken) {
      config.headers['X-XSRF-TOKEN'] = csrfToken
    }
  }

  const response = await fetch(url, config)

  if (response.status === 204) {
    return null
  }

  const contentType = response.headers.get('content-type')
  const data =
    contentType && contentType.includes('application/json')
      ? await response.json()
      : await response.text()

  if (!response.ok) {
    const errorMessage =
      (data && typeof data === 'object' && (data.message || data.error)) ||
      (typeof data === 'string' && data) ||
      `HTTP error ${response.status}`
    const err = new Error(errorMessage)
    err.status = response.status
    err.data = data
    throw err
  }

  return data
}
