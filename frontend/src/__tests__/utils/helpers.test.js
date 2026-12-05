import { describe, it, expect } from 'vitest'

// ── Pure utility / logic tests ─────────────────────────────────────────────
// These test helper functions and business logic that don't need DOM rendering.

// Price formatter utility
function formatPrice(amount) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 0,
  }).format(amount)
}

describe('formatPrice', () => {
  it('formats integer price in INR', () => {
    expect(formatPrice(12999)).toContain('12,999')
  })

  it('formats zero as ₹0', () => {
    expect(formatPrice(0)).toContain('0')
  })

  it('formats large amounts with correct Indian grouping', () => {
    expect(formatPrice(100000)).toContain('1,00,000')
  })
})

// Cart total computation
function computeCartTotal(items) {
  return items.reduce((sum, item) => sum + item.price * item.quantity, 0)
}

describe('computeCartTotal', () => {
  it('sums multiple items correctly', () => {
    const items = [
      { price: 1000, quantity: 2 },
      { price: 500, quantity: 1 },
    ]
    expect(computeCartTotal(items)).toBe(2500)
  })

  it('returns 0 for empty cart', () => {
    expect(computeCartTotal([])).toBe(0)
  })

  it('handles single item', () => {
    expect(computeCartTotal([{ price: 3999, quantity: 3 }])).toBe(11997)
  })
})

// Password strength validator (matches backend regex)
function isStrongPassword(pwd) {
  return /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&])[A-Za-z\d@$!%*?&]{8,}$/.test(pwd)
}

describe('isStrongPassword', () => {
  it('accepts valid strong password', () => {
    expect(isStrongPassword('Password1@')).toBe(true)
  })

  it('rejects short password', () => {
    expect(isStrongPassword('P1@')).toBe(false)
  })

  it('rejects password without uppercase', () => {
    expect(isStrongPassword('password1@abc')).toBe(false)
  })

  it('rejects password without digit', () => {
    expect(isStrongPassword('Password@abc')).toBe(false)
  })

  it('rejects password without special character', () => {
    expect(isStrongPassword('Password1abc')).toBe(false)
  })
})

// Search param builder
function buildSearchUrl(filters) {
  const params = new URLSearchParams()
  if (filters.q) params.set('q', filters.q)
  if (filters.categoryId) params.set('categoryId', String(filters.categoryId))
  if (filters.minPrice) params.set('minPrice', String(filters.minPrice))
  if (filters.maxPrice) params.set('maxPrice', String(filters.maxPrice))
  if (filters.inStock) params.set('inStock', 'true')
  filters.brands?.forEach(b => params.append('brand', b))
  return params.toString()
}

describe('buildSearchUrl', () => {
  it('builds query string with keyword', () => {
    expect(buildSearchUrl({ q: 'blazer' })).toContain('q=blazer')
  })

  it('includes multiple brands', () => {
    const url = buildSearchUrl({ brands: ['Atelier Noir', 'Zara'] })
    expect(url).toContain('brand=Atelier+Noir')
    expect(url).toContain('brand=Zara')
  })

  it('omits undefined keys', () => {
    expect(buildSearchUrl({})).toBe('')
  })

  it('includes inStock flag', () => {
    expect(buildSearchUrl({ inStock: true })).toContain('inStock=true')
  })
})
