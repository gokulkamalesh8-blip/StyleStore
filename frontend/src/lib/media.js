/**
 * Responsive image helper with lazy loading, async decoding, and
 * automatic WebP / multi-width srcSet generation for Cloudinary CDN URLs.
 */
export function getResponsiveImageProps(
  url,
  sizes = '(max-width: 640px) 50vw, (max-width: 1024px) 33vw, 25vw'
) {
  if (!url || typeof url !== 'string') {
    return {
      src: '/images/default-garment.svg',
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

  return {
    src: url,
    loading: 'lazy',
    decoding: 'async',
  }
}
