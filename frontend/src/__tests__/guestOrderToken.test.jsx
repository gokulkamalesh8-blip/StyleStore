import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import {
  saveGuestOrderToken,
  getGuestOrderToken,
  downloadOrderInvoice,
} from '../lib/guestOrderToken'
import OrderTrackingModal from '../components/OrderTrackingModal'

const mockUseAuth = vi.fn()
const mockApi = vi.fn()

vi.mock('../context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}))

vi.mock('../lib/api', () => ({
  API_BASE: 'http://localhost:4000',
  api: (...args) => mockApi(...args),
}))

describe('guestOrderToken & OrderTrackingModal guest access', () => {
  const originalFetch = globalThis.fetch
  const originalCreateObjectURL = URL.createObjectURL
  const originalRevokeObjectURL = URL.revokeObjectURL

  beforeEach(() => {
    sessionStorage.clear()
    vi.clearAllMocks()
    mockUseAuth.mockReturnValue({ user: null })
    URL.createObjectURL = vi.fn(() => 'blob:mock-invoice-url')
    URL.revokeObjectURL = vi.fn()
  })

  afterEach(() => {
    globalThis.fetch = originalFetch
    URL.createObjectURL = originalCreateObjectURL
    URL.revokeObjectURL = originalRevokeObjectURL
  })

  it('stores and retrieves guest checkout token using stylestore_guest_order_<orderId> in sessionStorage', () => {
    saveGuestOrderToken('101', 'guest-tok-101')

    expect(sessionStorage.getItem('stylestore_guest_order_101')).toBe('guest-tok-101')
    expect(getGuestOrderToken('101')).toBe('guest-tok-101')
  })

  it('keeps multiple guest orders isolated with their own respective tokens', () => {
    saveGuestOrderToken('201', 'token-order-201')
    saveGuestOrderToken('202', 'token-order-202')

    expect(getGuestOrderToken('201')).toBe('token-order-201')
    expect(getGuestOrderToken('202')).toBe('token-order-202')
    expect(getGuestOrderToken('203')).toBeNull()
  })

  it('preserves guest token access in sessionStorage across payment retry', () => {
    saveGuestOrderToken('301', 'retry-token-301')
    expect(getGuestOrderToken('301')).toBe('retry-token-301')

    // Simulate payment retry / re-saving or reading token before retry
    saveGuestOrderToken('301', 'retry-token-301')
    expect(sessionStorage.getItem('stylestore_guest_order_301')).toBe('retry-token-301')
    expect(getGuestOrderToken('301')).toBe('retry-token-301')
  })

  it('includes X-Guest-Token header on guest invoice request', async () => {
    saveGuestOrderToken('401', 'invoice-guest-tok')
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      blob: vi.fn().mockResolvedValue(new Blob(['pdf'], { type: 'application/pdf' })),
    })
    globalThis.fetch = fetchMock

    await downloadOrderInvoice('401', { isAuthenticated: false })

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('http://localhost:4000/api/orders/401/invoice')
    expect(options.headers['X-Guest-Token']).toBe('invoice-guest-tok')
  })

  it('throws a clear message and does not call fetch when guest token is missing for invoice', async () => {
    const fetchMock = vi.fn()
    globalThis.fetch = fetchMock

    await expect(downloadOrderInvoice('404', { isAuthenticated: false })).rejects.toThrow(
      /Guest access token is unavailable/i
    )
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('does NOT send X-Guest-Token header on authenticated invoice request', async () => {
    saveGuestOrderToken('501', 'should-not-be-sent')
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      blob: vi.fn().mockResolvedValue(new Blob(['pdf'], { type: 'application/pdf' })),
    })
    globalThis.fetch = fetchMock

    await downloadOrderInvoice('501', { isAuthenticated: true })

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [, options] = fetchMock.mock.calls[0]
    expect(options.headers['X-Guest-Token']).toBeUndefined()
  })

  it('OrderTrackingModal sends X-Guest-Token for guest tracking', async () => {
    saveGuestOrderToken('601', 'track-guest-tok')
    mockApi.mockResolvedValue({
      orderId: 601,
      currentStatus: 'CONFIRMED',
      trackingNumber: 'TRK601',
      milestones: [],
    })

    render(<OrderTrackingModal open={true} onClose={vi.fn()} initialOrderId="601" />)

    await waitFor(() => {
      expect(mockApi).toHaveBeenCalledWith('/api/orders/track?query=601', {
        auth: false,
        headers: { 'X-Guest-Token': 'track-guest-tok' },
      })
    })
  })

  it('OrderTrackingModal shows safe message without calling API when guest token is missing', async () => {
    render(<OrderTrackingModal open={true} onClose={vi.fn()} initialOrderId="602" />)

    await waitFor(() => {
      expect(
        screen.getByText(/Guest tracking requires the original checkout session token/i)
      ).toBeInTheDocument()
    })
    expect(mockApi).not.toHaveBeenCalled()
  })

  it('OrderTrackingModal does NOT send X-Guest-Token for authenticated tracking', async () => {
    mockUseAuth.mockReturnValue({ user: { id: 1, email: 'user@example.com' } })
    saveGuestOrderToken('603', 'unused-guest-tok')
    mockApi.mockResolvedValue({
      orderId: 603,
      currentStatus: 'SHIPPED',
      trackingNumber: 'TRK603',
      milestones: [],
    })

    render(<OrderTrackingModal open={true} onClose={vi.fn()} initialOrderId="603" />)

    await waitFor(() => {
      expect(mockApi).toHaveBeenCalledWith('/api/orders/track?query=603')
    })
  })
})
