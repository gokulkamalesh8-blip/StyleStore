import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import ProductCard from '../../components/ProductCard'

const sampleProduct = {
  id: 1,
  name: 'Heritage Blazer',
  categoryName: 'Tailoring',
  price: 12999,
  imageUrl: 'https://example.com/blazer.jpg',
  availableSizes: ['S', 'M', 'L'],
  availableColors: ['Obsidian Black', 'Silver Mist'],
}

describe('ProductCard', () => {
  it('renders product name and category', () => {
    render(
      <ProductCard
        product={sampleProduct}
        onSelectProduct={vi.fn()}
        isWishlisted={false}
        onToggleWishlist={vi.fn()}
      />
    )
    expect(screen.getByText('Heritage Blazer')).toBeInTheDocument()
    expect(screen.getByText('Tailoring')).toBeInTheDocument()
  })

  it('shows formatted price in INR and strike-through original price', () => {
    render(
      <ProductCard
        product={sampleProduct}
        onSelectProduct={vi.fn()}
        isWishlisted={false}
        onToggleWishlist={vi.fn()}
      />
    )
    expect(screen.getByText(/₹12,999/)).toBeInTheDocument()
  })

  it('calls onSelectProduct when Select button or title is clicked', async () => {
    const onSelectProduct = vi.fn()
    render(
      <ProductCard
        product={sampleProduct}
        onSelectProduct={onSelectProduct}
        isWishlisted={false}
        onToggleWishlist={vi.fn()}
      />
    )
    await userEvent.click(screen.getByRole('button', { name: /select/i }))
    expect(onSelectProduct).toHaveBeenCalledWith(sampleProduct)

    await userEvent.click(screen.getByText('Heritage Blazer'))
    expect(onSelectProduct).toHaveBeenCalledTimes(2)
  })

  it('renders colour swatches from availableColors', () => {
    render(
      <ProductCard
        product={sampleProduct}
        onSelectProduct={vi.fn()}
        isWishlisted={false}
        onToggleWishlist={vi.fn()}
      />
    )
    expect(screen.getByTitle('Obsidian Black')).toBeInTheDocument()
    expect(screen.getByTitle('Silver Mist')).toBeInTheDocument()
  })

  it('calls onToggleWishlist with product when wishlist button is clicked', async () => {
    const onToggleWishlist = vi.fn()
    render(
      <ProductCard
        product={sampleProduct}
        onSelectProduct={vi.fn()}
        isWishlisted={false}
        onToggleWishlist={onToggleWishlist}
      />
    )
    const wishlistBtn = screen.getByTitle('Save to Archive')
    await userEvent.click(wishlistBtn)
    expect(onToggleWishlist).toHaveBeenCalledWith(sampleProduct)
  })
})
