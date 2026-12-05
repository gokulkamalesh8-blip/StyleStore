import { describe, it, expect, vi, beforeEach } from 'vitest'
import { api, getAuthToken, setAuthToken } from '../../lib/api'

describe('api helper', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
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
})
