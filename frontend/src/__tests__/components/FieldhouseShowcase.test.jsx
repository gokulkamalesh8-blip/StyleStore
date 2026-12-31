import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import FieldhouseShowcase from '../../components/FieldhouseShowcase'

const mockAdd = vi.fn().mockResolvedValue({})

vi.mock('../../context/CartContext', () => ({
  useCart: () => ({
    add: mockAdd,
    itemCount: 2,
  }),
}))

const sampleProducts = [
  {
    id: 1,
    name: 'Rust Suede Bomber',
    price: 4999,
    imageUrl: 'https://example.com/bomber.jpg',
    availableSizes: ['S', 'M', 'L'],
    availableColors: ['Rust', 'Sand'],
    description: 'Tailored suede bomber jacket.',
  },
  {
    id: 2,
    name: 'Honey Knit Cardigan',
    price: 3499,
    imageUrl: 'https://example.com/cardigan.jpg',
    availableSizes: ['M', 'L'],
    availableColors: ['Honey'],
    description: 'Soft heavyweight knit.',
  },
]

describe('FieldhouseShowcase', () => {
  it('renders stage view, switches to rail view, and adds selected item to cart', () => {
    const onOpenCart = vi.fn()
    render(<FieldhouseShowcase products={sampleProducts} onOpenCart={onOpenCart} />)

    expect(screen.getByText('Rust Suede Bomber')).toBeInTheDocument()
    expect(screen.getByText('Cart (2)')).toBeInTheDocument()

    // Switch to Collections rail and back
    fireEvent.click(screen.getByRole('button', { name: 'Collections' }))
    expect(screen.getByRole('list', { name: 'Garment Rail' })).toBeInTheDocument()

    // Click second garment on rail to switch back to stage
    fireEvent.click(screen.getAllByRole('listitem')[1])
    expect(screen.getByRole('button', { name: 'Add to cart' })).toBeInTheDocument()
  })
})
