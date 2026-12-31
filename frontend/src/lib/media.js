export const FALLBACK_IMAGE = '/images/default-garment.svg'

/**
 * Responsive image helper with lazy loading, async decoding, and
 * automatic WebP / multi-width srcSet generation for Cloudinary & Unsplash URLs.
 */
export function getResponsiveImageProps(
  url,
  sizes = '(max-width: 640px) 50vw, (max-width: 1024px) 33vw, 25vw'
) {
  if (!url || typeof url !== 'string') {
    return {
      src: FALLBACK_IMAGE,
      loading: 'lazy',
      decoding: 'async',
    }
  }

  // Generate WebP + multi-width srcSet when served from Cloudinary
  if (url.includes('res.cloudinary.com') && url.includes('/image/upload/')) {
    const widths = [400, 800, 1200]
    const srcSet = widths
      .map(w => `${url.replace('/image/upload/', `/image/upload/f_webp,q_auto,w_${w}/`)} ${w}w`)
      .join(', ')
    const fallback = url.replace('/image/upload/', '/image/upload/f_webp,q_auto,w_800/')
    return {
      src: fallback,
      srcSet,
      sizes,
      loading: 'lazy',
      decoding: 'async',
    }
  }

  // Generate WebP + multi-width srcSet for Unsplash fashion photography
  if (url.includes('images.unsplash.com/')) {
    const base = url.split('?')[0]
    const widths = [400, 800, 1200]
    const srcSet = widths
      .map(w => `${base}?auto=format&fit=crop&fm=webp&w=${w}&q=80 ${w}w`)
      .join(', ')
    return {
      src: `${base}?auto=format&fit=crop&fm=webp&w=800&q=80`,
      srcSet,
      sizes,
      loading: 'lazy',
      decoding: 'async',
    }
  }

  return {
    src: url,
    loading: 'lazy',
    decoding: 'async',
  }
}
