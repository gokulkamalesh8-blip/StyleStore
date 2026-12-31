import { describe, it, expect } from 'vitest'
import { getResponsiveImageProps } from '../../lib/media'

describe('getResponsiveImageProps', () => {
  it('returns default local SVG fallback when url is empty', () => {
    const props = getResponsiveImageProps('')
    expect(props.src).toBe('/images/default-garment.svg')
    expect(props.loading).toBe('lazy')
    expect(props.decoding).toBe('async')
  })

  it('generates WebP srcSet for Cloudinary URLs', () => {
    const url = 'https://res.cloudinary.com/demo/image/upload/v1/stylestore/shirt.jpg'
    const props = getResponsiveImageProps(url)
    expect(props.src).toContain('/image/upload/f_webp,q_auto,w_800/')
    expect(props.srcSet).toContain('400w')
    expect(props.srcSet).toContain('800w')
    expect(props.srcSet).toContain('1200w')
    expect(props.loading).toBe('lazy')
    expect(props.decoding).toBe('async')
  })

  it('passes through local /images URLs with lazy + async decoding', () => {
    const props = getResponsiveImageProps('/images/oxford-shirt.svg')
    expect(props.src).toBe('/images/oxford-shirt.svg')
    expect(props.srcSet).toBeUndefined()
    expect(props.loading).toBe('lazy')
  })

  it('generates WebP srcSet for Unsplash URLs', () => {
    const url =
      'https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=900&q=80'
    const props = getResponsiveImageProps(url)
    expect(props.src).toContain('fm=webp&w=800')
    expect(props.srcSet).toContain('400w')
    expect(props.srcSet).toContain('1200w')
  })
})
