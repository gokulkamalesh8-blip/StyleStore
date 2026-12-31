import { useState } from 'react'
import { Heart, Star, ShoppingBag, Eye } from 'lucide-react'
import { FALLBACK_IMAGE, getResponsiveImageProps } from '../lib/media'
import { useTilt3D } from '../lib/useTilt3D'

const COLOR_HEX_MAP = {
  'Obsidian Black': '#0A0A0C',
  'Pitch Black': '#0A0A0C',
  'Midnight Noir': '#121217',
  'Midnight Black': '#141418',
  'Matte Black': '#1A1A1E',
  'Silver Mist': '#CBD5E1',
  'Charcoal Grey': '#334155',
  White: '#F8FAFC',
  'All White': '#FFFFFF',
  'Navy Blue': '#1E293B',
  'Deep Burgundy': '#4A0404',
  Beige: '#C2B280',
  'Olive Green': '#3F4E28',
  'Blush Pink': '#D4A5A5',
  'Teal Floral': '#1D4E5B',
  'Washed Indigo': '#3B5998',
  'Tan Brown': '#8B5A2B',
}

export default function ProductCard({ product, onSelectProduct, isWishlisted, onToggleWishlist }) {
  const [imgLoaded, setImgLoaded] = useState(false)
  const [imgFailed, setImgFailed] = useState(false)
  const { tilt, cardStyle, onMouseMove, onMouseLeave } = useTilt3D({ maxTilt: 7, scale: 1.015 })
  const originalPrice = product.price ? Math.round(product.price * 1.3) : 0
  const photoCount = product.galleryImages?.length || product.images?.length || 1
  const imgProps = imgFailed
    ? { src: FALLBACK_IMAGE, loading: 'lazy', decoding: 'async' }
    : getResponsiveImageProps(product.imageUrl)

  return (
    <div style={{ perspective: '1000px' }} className="h-full">
      <div
        onMouseMove={onMouseMove}
        onMouseLeave={onMouseLeave}
        style={cardStyle}
        className="group relative h-full flex flex-col bg-[#0b0b0e] rounded-2xl border border-neutral-900 overflow-hidden hover:border-neutral-600 hover:shadow-[0_25px_45px_rgba(0,0,0,0.85)] transition-colors duration-300"
      >
        {/* Specular 3D Light Glare */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 z-20 transition-opacity duration-300"
          style={{
            opacity: tilt.active ? 0.14 : 0,
            background: `radial-gradient(circle at ${tilt.glareX}% ${tilt.glareY}%, rgba(245,240,232,0.7), transparent 55%)`,
          }}
        />

        {/* Product Image Stage */}
        <div
          className="relative aspect-[3/4] w-full bg-[#101014] overflow-hidden cursor-pointer"
          onClick={() => onSelectProduct(product)}
        >
          {!imgLoaded && (
            <div aria-hidden="true" className="absolute inset-0 bg-neutral-900 animate-pulse" />
          )}

          <img
            {...imgProps}
            alt={product.name}
            width={600}
            height={800}
            onLoad={() => setImgLoaded(true)}
            onError={() => {
              setImgFailed(true)
              setImgLoaded(true)
            }}
            className={`h-full w-full object-cover object-center group-hover:scale-105 transition-all duration-700 ease-out ${
              imgLoaded ? 'opacity-90 group-hover:opacity-100' : 'opacity-0'
            }`}
          />

          {/* Ambient Overlay Vignette */}
          <div className="absolute inset-0 bg-gradient-to-t from-[#0b0b0e] via-transparent to-transparent opacity-60 group-hover:opacity-30 transition-opacity" />

          {/* Top Badges (elevated in Z-plane) */}
          <div
            style={{ transform: 'translateZ(24px)' }}
            className="absolute top-3 left-3 flex items-center gap-1.5 z-10"
          >
            <span className="px-2.5 py-0.5 bg-black/80 backdrop-blur-md border border-neutral-800 text-neutral-300 text-[9px] font-mono tracking-[0.2em] uppercase rounded-full">
              {product.brand || 'Atelier'}
            </span>
            {photoCount > 1 && (
              <span className="px-2 py-0.5 bg-black/80 backdrop-blur-md border border-neutral-800 text-neutral-300 text-[9px] font-mono rounded-full">
                {photoCount} views
              </span>
            )}
          </div>

          {/* Wishlist Button */}
          <button
            onClick={e => {
              e.stopPropagation()
              onToggleWishlist(product)
            }}
            className={`absolute top-3 right-3 p-2 rounded-full backdrop-blur-md border transition-all z-10 ${
              isWishlisted
                ? 'bg-neutral-200 text-neutral-950 border-white'
                : 'bg-black/60 border-neutral-800 text-neutral-400 hover:text-white hover:border-neutral-600'
            }`}
            title="Save to Archive"
          >
            <Heart className={`w-3.5 h-3.5 ${isWishlisted ? 'fill-current' : ''}`} />
          </button>

          {/* Quick View Hover Indicator */}
          <div className="absolute inset-x-0 bottom-0 p-3 bg-gradient-to-t from-black via-black/60 to-transparent opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
            <span className="inline-flex items-center gap-1.5 text-[10px] font-mono tracking-widest text-neutral-300 uppercase">
              <Eye className="w-3.5 h-3.5" /> Inspect Garment
            </span>
          </div>
        </div>

        {/* Info Section */}
        <div className="p-4 sm:p-5 flex flex-col flex-1">
          {/* Category & Rating */}
          <div className="flex items-center justify-between text-[10px] font-mono tracking-[0.2em] text-neutral-500 uppercase mb-1">
            <span>{product.categoryName || 'Apparel'}</span>
            <div className="flex items-center gap-1 text-neutral-400">
              <Star className="w-3 h-3 fill-neutral-400 stroke-neutral-400" />
              <span className="font-bold">4.9</span>
            </div>
          </div>

          {/* Title */}
          <h3
            onClick={() => onSelectProduct(product)}
            className="font-serif text-base font-semibold text-neutral-100 group-hover:text-white transition-colors cursor-pointer line-clamp-1 mb-2"
          >
            {product.name}
          </h3>

          {/* Color Swatches */}
          {product.availableColors && product.availableColors.length > 0 && (
            <div className="flex items-center gap-1.5 mb-4">
              {product.availableColors.slice(0, 4).map((color, idx) => (
                <span
                  key={idx}
                  title={color}
                  className="w-3 h-3 rounded-full border border-neutral-700 shadow-sm"
                  style={{ backgroundColor: COLOR_HEX_MAP[color] || '#333' }}
                />
              ))}
              {product.availableColors.length > 4 && (
                <span className="text-[9px] font-mono text-neutral-600">
                  +{product.availableColors.length - 4}
                </span>
              )}
            </div>
          )}

          {/* Price & Action */}
          <div className="mt-auto pt-3 flex items-center justify-between border-t border-neutral-900">
            <div className="flex items-baseline gap-2">
              <span className="font-mono text-sm sm:text-base font-bold text-white">
                ₹{Number(product.price).toLocaleString('en-IN')}
              </span>
              {originalPrice > 0 && (
                <span className="font-mono text-[11px] text-neutral-600 line-through">
                  ₹{originalPrice.toLocaleString('en-IN')}
                </span>
              )}
            </div>

            <button
              onClick={() => onSelectProduct(product)}
              className="px-3 py-1.5 bg-neutral-900 hover:bg-white hover:text-black border border-neutral-800 text-neutral-300 rounded-lg text-[10px] font-mono tracking-widest uppercase transition-all flex items-center gap-1"
            >
              <ShoppingBag className="w-3 h-3" /> Select
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}
