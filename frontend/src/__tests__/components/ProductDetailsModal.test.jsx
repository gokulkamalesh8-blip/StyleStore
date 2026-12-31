import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

vi.mock('framer-motion', () => ({
  motion: {
    img: ({ children, ...rest }) => <img {...rest}>{children}</img>,
  },
  AnimatePresence: ({ children }) => children,
}))

vi.mock('../../lib/api', () => ({
  API_BASE: 'http://localhost:8080',
  api: vi.fn().mockResolvedValue([]),
}))

import ProductDetailsModal from '../../components/ProductDetailsModal'

const sampleProduct = {
  id: 1,
  name: 'Savile Wool Blazer',
  categoryName: "Men's Wear",
  description: 'Tailored Italian wool blazer.',
  price: 8999,
  imageUrl: 'https://images.unsplash.com/photo-1507679799987-c73779587ccf?w=900',
  images: [
    {
      id: 1,
      imageUrl: 'https://images.unsplash.com/photo-1507679799987-c73779587ccf?w=900',
      viewType: 'FRONT',
      sortOrder: 0,
    },
    {
      id: 2,
      imageUrl: 'https://images.unsplash.com/photo-1594938298603-c8148c4dae35?w=900',
      viewType: 'SIDE',
      sortOrder: 1,
    },
    {
      id: 3,
      imageUrl: 'https://images.unsplash.com/photo-1617137984095-74e4e5e3613f?w=900',
      viewType: 'DETAIL',
      sortOrder: 2,
    },
    {
      id: 4,
      imageUrl: 'https://images.unsplash.com/photo-1490578474895-699cd4e2cf59?w=900',
      viewType: 'MODEL',
      sortOrder: 3,
    },
  ],
  availableSizes: ['M', 'L'],
  availableColors: ['Obsidian Black'],
  variants: [
    { id: 10, size: 'M', color: 'Obsidian Black', sku: 'BLZ-M-1', stockQuantity: 10 },
    { id: 11, size: 'L', color: 'Obsidian Black', sku: 'BLZ-L-2', stockQuantity: 0 },
  ],
  totalStock: 10,
}

describe('ProductDetailsModal gallery & interactions', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    globalThis.fetch = vi.fn().mockResolvedValue({
      json: async () => ({ totalReviews: 0, reviews: [] }),
    })
  })

  it('switches main image when clicking angle thumbnails and opens enlarged lightbox', async () => {
    render(
      <ProductDetailsModal
        product={sampleProduct}
        onClose={vi.fn()}
        onAddToCart={vi.fn()}
        onDirectBuyNow={vi.fn()}
        isWishlisted={false}
        onToggleWishlist={vi.fn()}
        onOpenSizeGuide={vi.fn()}
      />
    )

    expect(screen.getByText('1 / 4')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /on model thumbnail/i }))
    expect(screen.getByText('4 / 4')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: /open enlarged view/i }))
    expect(
      screen.getByRole('dialog', { name: /enlarged product image viewer/i })
    ).toBeInTheDocument()
  })

  it('disables out-of-stock size button and submits Add to Bag for in-stock size', async () => {
    const onAddToCart = vi.fn()
    render(
      <ProductDetailsModal
        product={sampleProduct}
        onClose={vi.fn()}
        onAddToCart={onAddToCart}
        onDirectBuyNow={vi.fn()}
        isWishlisted={false}
        onToggleWishlist={vi.fn()}
        onOpenSizeGuide={vi.fn()}
      />
    )

    expect(screen.getByRole('button', { name: 'L' })).toBeDisabled()
    await userEvent.click(screen.getByRole('button', { name: /add to bag/i }))
    expect(onAddToCart).toHaveBeenCalledWith(
      expect.objectContaining({ id: 1, selectedSize: 'M', quantity: 1 })
    )
  })
})
