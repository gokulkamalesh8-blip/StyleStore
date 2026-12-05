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

export async function api(endpoint, options = {}) {
  const { auth = true, headers = {}, body, ...customConfig } = options

  const config = {
    method: options.method || (body ? 'POST' : 'GET'),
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
