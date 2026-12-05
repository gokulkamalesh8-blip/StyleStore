import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

const mockUpdateQuantity = vi.fn()
const mockRemove = vi.fn()
const mockDismissNotice = vi.fn()

let mockCartState = {
  items: [],
  itemCount: 0,
  subtotal: 0,
  hasIssues: false,
  notices: [],
}

vi.mock('../../context/CartContext', () => ({
  useCart: () => ({
    ...mockCartState,
    updateQuantity: mockUpdateQuantity,
    remove: mockRemove,
    dismissNotice: mockDismissNotice,
  }),
}))

import CartDrawer from '../../components/CartDrawer'

describe('CartDrawer', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mockCartState = {
      items: [],
      itemCount: 0,
      subtotal: 0,
      hasIssues: false,
      notices: [],
    }
  })

  it('returns null when isOpen is false', () => {
    const { container } = render(
      <CartDrawer isOpen={false} onClose={vi.fn()} onProceedToCheckout={vi.fn()} />
    )
    expect(container.firstChild).toBeNull()
  })

  it('shows empty bag message when there are no items', () => {
    render(<CartDrawer isOpen={true} onClose={vi.fn()} onProceedToCheckout={vi.fn()} />)
    expect(screen.getByText(/your bag is empty/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /explore collection/i })).toBeInTheDocument()
  })

  it('renders cart items, unlocks complimentary courier above ₹1,499, and proceeds to checkout', async () => {
    mockCartState = {
      items: [
        {
          id: 11,
          productName: 'Cashmere Overcoat',
          size: 'L',
          colour: 'Obsidian Black',
          quantity: 1,
          unitPrice: 18999,
          lineTotal: 18999,
        },
      ],
      itemCount: 1,
      subtotal: 18999,
      hasIssues: false,
      notices: [],
    }

    const onClose = vi.fn()
    const onProceedToCheckout = vi.fn()

    render(<CartDrawer isOpen={true} onClose={onClose} onProceedToCheckout={onProceedToCheckout} />)

    expect(screen.getByText('Cashmere Overcoat')).toBeInTheDocument()
    expect(screen.getByText(/Complimentary Express Courier Unlocked/i)).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: '+' }))
    expect(mockUpdateQuantity).toHaveBeenCalledWith(11, 2)

    await userEvent.click(screen.getByRole('button', { name: /proceed to checkout/i }))
    expect(onClose).toHaveBeenCalled()
    expect(onProceedToCheckout).toHaveBeenCalled()
  })

  it('disables checkout button when hasIssues is true', () => {
    mockCartState = {
      items: [
        {
          id: 12,
          productName: 'Silk Shirt',
          size: 'M',
          colour: 'White',
          quantity: 1,
          unitPrice: 2999,
          lineTotal: 2999,
          issue: 'Sold out',
        },
      ],
      itemCount: 1,
      subtotal: 2999,
      hasIssues: true,
      notices: [],
    }

    render(<CartDrawer isOpen={true} onClose={vi.fn()} onProceedToCheckout={vi.fn()} />)
    expect(screen.getByRole('button', { name: /proceed to checkout/i })).toBeDisabled()
  })
})
