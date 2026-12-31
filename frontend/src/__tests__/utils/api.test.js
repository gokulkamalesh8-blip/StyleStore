import { describe, it, expect, vi, beforeEach } from 'vitest'
import { api, getAuthToken, setAuthToken, getCsrfTokenFromCookie } from '../../lib/api'

describe('api helper', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/'
  })

  it('legacy token shims return null and never read localStorage', () => {
    expect(getAuthToken()).toBeNull()
    expect(() => setAuthToken('abc')).not.toThrow()
  })

  it('sends JSON request with credentials: include and returns parsed JSON', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      })
    )

    const result = await api('/api/products', { auth: false })

    expect(result).toEqual({ ok: true })
    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/products',
      expect.objectContaining({
        method: 'GET',
        credentials: 'include',
      })
    )
  })

  it('returns null on 204 No Content', async () => {
    document.cookie = 'XSRF-TOKEN=test-token'
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(new Response(null, { status: 204 }))
    const res = await api('/api/cart/items/1', { method: 'DELETE' })
    expect(res).toBeNull()
  })

  it('throws Error with status and backend message on non-OK response', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify({ message: 'Unauthorized action' }), {
        status: 401,
        headers: { 'content-type': 'application/json' },
      })
    )

    await expect(api('/api/auth/me')).rejects.toMatchObject({
      message: 'Unauthorized action',
      status: 401,
    })
  })

  it('strips Content-Type header when sending FormData', async () => {
    document.cookie = 'XSRF-TOKEN=test-token'
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify({ url: '/img.png' }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      })
    )

    const formData = new FormData()
    await api('/api/uploads/image', { method: 'POST', body: formData })

    const passedConfig = fetchMock.mock.calls[0][1]
    expect(passedConfig.headers['Content-Type']).toBeUndefined()
    expect(passedConfig.body).toBe(formData)
  })

  it('GET requests do not trigger /api/auth/csrf bootstrap and do not send X-XSRF-TOKEN', async () => {
    document.cookie = 'XSRF-TOKEN=existing-token'
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify({ items: [] }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      })
    )

    await api('/api/products')

    expect(fetchMock).toHaveBeenCalledTimes(1)
    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/products',
      expect.objectContaining({
        method: 'GET',
        credentials: 'include',
      })
    )
    expect(fetchMock.mock.calls[0][1].headers['X-XSRF-TOKEN']).toBeUndefined()
  })

  it.each(['POST', 'PUT', 'PATCH', 'DELETE'])(
    '%s requests read XSRF-TOKEN from document.cookie and send X-XSRF-TOKEN',
    async method => {
      document.cookie = `XSRF-TOKEN=${encodeURIComponent('csrf-abc/123=')}`
      expect(getCsrfTokenFromCookie()).toBe('csrf-abc/123=')

      const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
        new Response(JSON.stringify({ ok: true }), {
          status: 200,
          headers: { 'content-type': 'application/json' },
        })
      )

      await api('/api/orders', { method })

      expect(fetchMock).toHaveBeenCalledTimes(1)
      expect(fetchMock.mock.calls[0][1].headers['X-XSRF-TOKEN']).toBe('csrf-abc/123=')
      expect(fetchMock.mock.calls[0][1].credentials).toBe('include')
    }
  )

  it('missing XSRF-TOKEN cookie triggers GET /api/auth/csrf bootstrap before mutating request', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async url => {
      if (url === 'http://localhost:8080/api/auth/csrf') {
        document.cookie = 'XSRF-TOKEN=bootstrapped-token'
        return new Response(null, { status: 204 })
      }
      return new Response(JSON.stringify({ created: true }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      })
    })

    const result = await api('/api/orders', { method: 'POST', body: { item: 1 } })

    expect(result).toEqual({ created: true })
    expect(fetchMock).toHaveBeenCalledTimes(2)
    expect(fetchMock).toHaveBeenNthCalledWith(1, 'http://localhost:8080/api/auth/csrf', {
      method: 'GET',
      credentials: 'include',
    })
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      'http://localhost:8080/api/orders',
      expect.objectContaining({
        method: 'POST',
        credentials: 'include',
        headers: expect.objectContaining({
          'X-XSRF-TOKEN': 'bootstrapped-token',
        }),
      })
    )
  })

  it('concurrent mutations trigger a single GET /api/auth/csrf request and both receive X-XSRF-TOKEN', async () => {
    let csrfCalls = 0
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async url => {
      if (url === 'http://localhost:8080/api/auth/csrf') {
        csrfCalls += 1
        document.cookie = 'XSRF-TOKEN=shared-csrf-token'
        return new Response(null, { status: 204 })
      }
      return new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      })
    })

    const [resA, resB] = await Promise.all([
      api('/api/a', { method: 'POST', body: {} }),
      api('/api/b', { method: 'POST', body: {} }),
    ])

    expect(resA).toEqual({ ok: true })
    expect(resB).toEqual({ ok: true })
    expect(csrfCalls).toBe(1)
    expect(fetchMock).toHaveBeenCalledTimes(3)

    const mutationCalls = fetchMock.mock.calls.filter(
      ([url]) => url !== 'http://localhost:8080/api/auth/csrf'
    )
    expect(mutationCalls).toHaveLength(2)
    for (const [, config] of mutationCalls) {
      expect(config.headers['X-XSRF-TOKEN']).toBe('shared-csrf-token')
    }
  })

  it('clears csrfBootstrapPromise on failed bootstrap so a subsequent mutation retries', async () => {
    let csrfAttempt = 0
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async url => {
      if (url === 'http://localhost:8080/api/auth/csrf') {
        csrfAttempt += 1
        if (csrfAttempt === 1) {
          return new Response(null, { status: 500 })
        }
        document.cookie = 'XSRF-TOKEN=retried-csrf-token'
        return new Response(null, { status: 204 })
      }
      return new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      })
    })

    await expect(api('/api/a', { method: 'POST', body: {} })).rejects.toThrow(
      'Failed to initialize CSRF token'
    )

    const result = await api('/api/b', { method: 'POST', body: {} })
    expect(result).toEqual({ ok: true })
    expect(csrfAttempt).toBe(2)

    const lastCall = fetchMock.mock.calls[fetchMock.mock.calls.length - 1]
    expect(lastCall[0]).toBe('http://localhost:8080/api/b')
    expect(lastCall[1].headers['X-XSRF-TOKEN']).toBe('retried-csrf-token')
  })
})
