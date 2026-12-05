import React, { useState, useRef } from 'react'
import { API_BASE, api } from '../lib/api'
import { useModalFocusTrap } from '../lib/useModalFocusTrap'
import {
  X,
  Heart,
  Star,
  ShoppingBag,
  ShieldCheck,
  Truck,
  RefreshCw,
  Ruler,
  Zap,
  Flag,
  CheckCircle,
  ZoomIn,
  Bell,
  ChevronRight,
} from 'lucide-react'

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

export default function ProductDetailsModal({
  product,
  onClose,
  onAddToCart,
  onDirectBuyNow,
  onSelectProduct,
  isWishlisted,
  onToggleWishlist,
  onOpenSizeGuide,
}) {
  const variants = product?.variants || []
  const sizes = product?.availableSizes || []
  const colors = product?.availableColors || []
  const modalRef = useRef(null)
  useModalFocusTrap(!!product, modalRef, onClose)

  const [selectedSize, setSelectedSize] = useState(sizes[0] || '')
  const [selectedColor, setSelectedColor] = useState(colors[0] || '')
  const [quantity, setQuantity] = useState(1)
  const [reviewsData, setReviewsData] = useState(null)
  const [reportSuccessId, setReportSuccessId] = useState(null)
  const [activeImageIdx, setActiveImageIdx] = useState(0)
  const [zoomed, setZoomed] = useState(false)
  const [relatedProducts, setRelatedProducts] = useState([])
  const [alertEmail, setAlertEmail] = useState('')
  const [alertMsg, setAlertMsg] = useState('')
  const [pinInput, setPinInput] = useState('')
  const [pinEstimate, setPinEstimate] = useState(null)
  const [pinErr, setPinErr] = useState('')

  const fetchReviews = () => {
    if (!product?.id) return
    fetch(`${API_BASE}/api/products/${product.id}/reviews`)
      .then(res => res.json())
      .then(setReviewsData)
      .catch(() => {})
  }

  React.useEffect(() => {
    if (product?.id) {
      setSelectedSize(product.availableSizes?.[0] || '')
      setSelectedColor(product.availableColors?.[0] || '')
      setQuantity(1)
      setActiveImageIdx(0)
      setZoomed(false)
      setAlertMsg('')
      setPinEstimate(null)
      setPinErr('')
      fetchReviews()

      // Fetch related products in the same category
      api(`/api/products/${product.id}/related`, { auth: false })
        .then(data => setRelatedProducts(Array.isArray(data) ? data : []))
        .catch(() => setRelatedProducts([]))

      // Record in Recently Viewed (localStorage, max 6)
      try {
        const key = 'stylestore_recently_viewed'
        const prev = JSON.parse(localStorage.getItem(key) || '[]')
        const entry = {
          id: product.id,
          name: product.name,
          price: product.price,
          imageUrl: product.imageUrl,
          categoryName: product.categoryName,
          availableSizes: product.availableSizes,
          availableColors: product.availableColors,
          variants: product.variants,
        }
        const updated = [entry, ...prev.filter(p => p.id !== product.id)].slice(0, 6)
        localStorage.setItem(key, JSON.stringify(updated))
      } catch {
        // ignore storage errors
      }
    }
  }, [product?.id])

  if (!product) return null

  const galleryImages = [product.imageUrl, ...(product.galleryImages || [])].filter(Boolean)
  const displayedImages =
    galleryImages.length > 1
      ? galleryImages
      : [galleryImages[0], galleryImages[0], galleryImages[0]].filter(Boolean)

  const handleReportReview = async reviewId => {
    const reason = prompt(
      'Please specify why this review should be reported (e.g. Inappropriate language, spam, incorrect item):',
      'Inappropriate content'
    )
    if (!reason) return
    try {
      const res = await fetch(`${API_BASE}/api/products/reviews/${reviewId}/report`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ reason }),
      })
      if (res.ok) {
        setReportSuccessId(reviewId)
        setTimeout(() => setReportSuccessId(null), 3500)
        fetchReviews()
      }
    } catch {
      alert('Report could not be delivered at this time.')
    }
  }

  // Find matching variant
  const currentVariant =
    variants.find(
      v =>
        (!selectedSize || v.size.toLowerCase() === selectedSize.toLowerCase()) &&
        (!selectedColor || v.color.toLowerCase() === selectedColor.toLowerCase())
    ) || variants[0]

  const stock = currentVariant ? currentVariant.stockQuantity : product.totalStock || 0
  const isOutOfStock = stock <= 0

  const buildCartItem = () => ({
    id: product.id,
    name: product.name,
    price: product.price,
    imageUrl: product.imageUrl,
    categoryName: product.categoryName,
    selectedSize,
    selectedColor,
    variantId: currentVariant ? currentVariant.id : null,
    sku: currentVariant ? currentVariant.sku : null,
    quantity,
  })

  const handleSubscribeAlert = async e => {
    e.preventDefault()
    setAlertMsg('')
    try {
      const res = await api(`/api/products/${product.id}/stock-alert`, {
        auth: false,
        method: 'POST',
        body: { email: alertEmail, size: selectedSize, color: selectedColor },
      })
      setAlertMsg(res.message || 'Subscribed to back-in-stock alerts.')
      setAlertEmail('')
    } catch (err) {
      setAlertMsg(err.message || 'Could not subscribe.')
    }
  }

  const handleCheckPin = async () => {
    setPinErr('')
    setPinEstimate(null)
    if (!/^[1-9][0-9]{5}$/.test(pinInput.trim())) {
      setPinErr('Enter a valid 6-digit PIN code.')
      return
    }
    try {
      const res = await api(
        `/api/delivery/estimate?pinCode=${encodeURIComponent(pinInput.trim())}`,
        {
          auth: false,
        }
      )
      setPinEstimate(res)
    } catch (err) {
      setPinErr(err.message || 'Delivery check failed.')
    }
  }

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label={product.name}
      className="fixed inset-0 z-50 overflow-y-auto bg-black/80 backdrop-blur-md flex items-center justify-center p-3 sm:p-6 animate-in fade-in duration-200"
    >
      <div
        ref={modalRef}
        className="bg-[#0b0b0e] rounded-3xl max-w-4xl w-full shadow-[0_25px_60px_rgba(0,0,0,0.95)] relative border border-neutral-800 overflow-hidden my-auto max-h-[92vh] flex flex-col md:flex-row text-neutral-100"
      >
        {/* Close Button */}
        <button
          type="button"
          aria-label="Close product details"
          onClick={onClose}
          className="absolute top-4 right-4 z-20 p-2 bg-neutral-900/80 hover:bg-white hover:text-black rounded-full text-neutral-400 transition-colors border border-neutral-800"
        >
          <X className="w-5 h-5" />
        </button>

        {/* Left Column: Image Gallery Showcase with Click-to-Zoom */}
        <div className="md:w-1/2 bg-[#060608] relative p-6 flex flex-col items-center justify-center border-b md:border-b-0 md:border-r border-neutral-900">
          <div
            onClick={() => setZoomed(z => !z)}
            title={zoomed ? 'Click to reset zoom' : 'Click to zoom'}
            className={`relative w-full aspect-[3/4] max-h-[420px] rounded-2xl overflow-hidden group ${
              zoomed ? 'cursor-zoom-out' : 'cursor-zoom-in'
            }`}
          >
            <div className="absolute inset-4 rounded-full bg-white/[0.04] blur-2xl pointer-events-none" />

            <img
              src={displayedImages[activeImageIdx] || product.imageUrl}
              alt={`${product.name} view ${activeImageIdx + 1}`}
              className={`w-full h-full object-cover object-center relative z-10 transition-transform duration-500 ${
                zoomed ? 'scale-150' : 'scale-100'
              }`}
            />

            <button
              type="button"
              aria-label="Toggle image zoom"
              onClick={e => {
                e.stopPropagation()
                setZoomed(z => !z)
              }}
              className="absolute bottom-3 right-3 z-20 p-2 rounded-full bg-black/70 border border-neutral-700 text-neutral-300 hover:text-white"
            >
              <ZoomIn className="w-4 h-4" />
            </button>

            {isOutOfStock && (
              <div className="absolute inset-0 z-20 bg-black/70 backdrop-blur-xs flex items-center justify-center">
                <span className="px-4 py-1.5 bg-neutral-900 border border-neutral-700 text-neutral-300 font-mono text-xs uppercase tracking-widest rounded-full">
                  Archived / Sold Out
                </span>
              </div>
            )}
          </div>

          {/* Thumbnail Strip */}
          {displayedImages.length > 1 && (
            <div className="mt-3 flex items-center gap-2">
              {displayedImages.map((imgUrl, idx) => (
                <button
                  key={idx}
                  type="button"
                  aria-label={`View image ${idx + 1}`}
                  onClick={() => {
                    setActiveImageIdx(idx)
                    setZoomed(false)
                  }}
                  className={`w-12 h-14 rounded-lg overflow-hidden border transition-all ${
                    activeImageIdx === idx
                      ? 'border-white ring-1 ring-white/40'
                      : 'border-neutral-800 opacity-60 hover:opacity-100'
                  }`}
                >
                  <img src={imgUrl} alt="" className="w-full h-full object-cover" />
                </button>
              ))}
            </div>
          )}

          <div className="mt-4 flex items-center justify-between w-full px-2 text-[10px] font-mono tracking-widest uppercase text-neutral-500">
            <span>SKU: {currentVariant?.sku || 'REGENT-001'}</span>
            <span>Artisanal 360gsm Pique</span>
          </div>
        </div>

        {/* Right Column: Garment Details & Controls */}
        <div className="md:w-1/2 p-6 sm:p-8 flex flex-col overflow-y-auto max-h-[500px] md:max-h-[90vh]">
          {/* Breadcrumbs */}
          <nav
            aria-label="Product breadcrumb"
            className="flex items-center gap-1.5 text-[10px] font-mono text-neutral-500 mb-3"
          >
            <span>Home</span>
            <ChevronRight className="w-3 h-3" aria-hidden="true" />
            <span>{product.categoryName || 'Collection'}</span>
            <ChevronRight className="w-3 h-3" aria-hidden="true" />
            <span className="text-neutral-300 truncate">{product.name}</span>
          </nav>

          <div className="flex items-center justify-between text-[10px] font-mono tracking-[0.25em] uppercase text-neutral-500 mb-1">
            <span>{product.categoryName}</span>
            <div className="flex items-center gap-1 text-neutral-300">
              <Star className="w-3.5 h-3.5 fill-neutral-300 stroke-neutral-300" />
              <span className="font-bold">4.9</span>
              <span className="text-neutral-500">(Masterpiece)</span>
            </div>
          </div>

          <h2 className="font-serif text-2xl sm:text-3xl font-bold text-white mb-2 leading-tight">
            {product.name}
          </h2>

          {/* Pricing */}
          <div className="flex items-baseline gap-3 mb-4">
            <span className="font-mono text-2xl font-bold text-white">
              ₹{Number(product.price).toLocaleString('en-IN')}
            </span>
            <span className="font-mono text-xs text-neutral-600 line-through">
              ₹{Math.round(product.price * 1.3).toLocaleString('en-IN')}
            </span>
            <span className="text-[10px] font-mono tracking-widest uppercase text-neutral-300 bg-neutral-900 border border-neutral-800 px-2 py-0.5 rounded">
              Complimentary Courier
            </span>
          </div>

          {/* Description */}
          <p className="text-xs sm:text-sm text-neutral-400 leading-relaxed font-light mb-6">
            {product.description}
          </p>

          <hr className="border-neutral-900 mb-5" />

          {/* Color Selector */}
          {colors.length > 0 && (
            <div className="mb-5">
              <div className="flex justify-between items-center mb-2">
                <label className="text-[10px] font-mono tracking-widest uppercase text-neutral-400">
                  Select Shade: <span className="text-white font-bold">{selectedColor}</span>
                </label>
              </div>
              <div className="flex flex-wrap gap-2">
                {colors.map(color => {
                  const isSelected = selectedColor === color
                  return (
                    <button
                      key={color}
                      onClick={() => setSelectedColor(color)}
                      className={`flex items-center gap-2 px-3 py-1.5 rounded-full border text-xs font-mono transition-all ${
                        isSelected
                          ? 'border-white bg-neutral-900 text-white shadow-[0_0_15px_rgba(255,255,255,0.1)]'
                          : 'border-neutral-800 bg-[#060608] text-neutral-400 hover:border-neutral-600'
                      }`}
                    >
                      <span
                        className="w-3 h-3 rounded-full border border-neutral-700"
                        style={{ backgroundColor: COLOR_HEX_MAP[color] || '#333' }}
                      />
                      {color}
                    </button>
                  )
                })}
              </div>
            </div>
          )}

          {/* Size Selector */}
          {sizes.length > 0 && (
            <div className="mb-5">
              <div className="flex justify-between items-center mb-2">
                <label className="text-[10px] font-mono tracking-widest uppercase text-neutral-400">
                  Select Sizing:
                </label>
                <button
                  onClick={onOpenSizeGuide}
                  className="inline-flex items-center gap-1 text-[11px] font-mono tracking-wider text-neutral-400 hover:text-white underline transition-colors"
                >
                  <Ruler className="w-3 h-3" /> Fit & Size Guide
                </button>
              </div>
              <div className="grid grid-cols-4 sm:grid-cols-6 gap-2">
                {sizes.map(size => {
                  const isSelected = selectedSize === size
                  const matchingForSize = variants.filter(
                    v =>
                      v.size?.toLowerCase() === size.toLowerCase() &&
                      (!selectedColor || v.color?.toLowerCase() === selectedColor.toLowerCase())
                  )
                  const sizeInStock =
                    matchingForSize.length === 0 ||
                    matchingForSize.some(v => (v.stockQuantity || 0) > 0)
                  return (
                    <button
                      key={size}
                      type="button"
                      disabled={!sizeInStock}
                      onClick={() => setSelectedSize(size)}
                      title={sizeInStock ? `Size ${size}` : `Size ${size} — Out of stock`}
                      className={`py-2 rounded-xl text-xs font-mono font-bold uppercase transition-all ${
                        !sizeInStock
                          ? 'bg-neutral-950 border border-neutral-900 text-neutral-600 line-through opacity-50 cursor-not-allowed'
                          : isSelected
                            ? 'bg-white text-black shadow-lg ring-2 ring-white/20'
                            : 'bg-neutral-900 border border-neutral-800 text-neutral-300 hover:bg-neutral-800'
                      }`}
                    >
                      {size}
                    </button>
                  )
                })}
              </div>
            </div>
          )}

          {/* Stock Indicator */}
          <div className="mb-6 flex items-center gap-2 text-xs font-mono">
            <span
              className={`w-2 h-2 rounded-full ${
                isOutOfStock ? 'bg-rose-500' : stock < 5 ? 'bg-amber-400' : 'bg-emerald-400'
              }`}
            />
            <span className="text-neutral-400 text-[11px]">
              {isOutOfStock
                ? 'Out of stock for this selection'
                : stock < 5
                  ? `Limited Run: Only ${stock} pieces left in reserve`
                  : `In Stock: ${stock} pieces available`}
            </span>
          </div>

          {/* Actions: Add to Bag & Buy Now */}
          <div className="flex flex-col gap-2.5 mb-6">
            <div className="flex gap-2.5">
              {/* Quantity */}
              <div className="flex items-center border border-neutral-800 rounded-xl bg-neutral-900">
                <button
                  onClick={() => setQuantity(Math.max(1, quantity - 1))}
                  className="px-3 py-2 text-neutral-400 hover:text-white font-mono font-bold text-xs"
                >
                  -
                </button>
                <span className="px-2 text-xs font-mono font-bold text-white">{quantity}</span>
                <button
                  onClick={() => setQuantity(Math.min(stock, quantity + 1))}
                  className="px-3 py-2 text-neutral-400 hover:text-white font-mono font-bold text-xs"
                >
                  +
                </button>
              </div>

              {/* Add to Bag */}
              <button
                onClick={() => onAddToCart(buildCartItem())}
                disabled={isOutOfStock}
                className={`flex-1 py-3 px-5 rounded-xl font-mono text-xs uppercase tracking-widest flex items-center justify-center gap-2 border transition-all ${
                  isOutOfStock
                    ? 'bg-neutral-900 border-neutral-800 text-neutral-600 cursor-not-allowed'
                    : 'bg-neutral-900 hover:bg-neutral-800 border-neutral-700 text-white shadow-md'
                }`}
              >
                <ShoppingBag className="w-3.5 h-3.5" />
                {isOutOfStock ? 'Sold Out' : 'Add to Bag'}
              </button>

              {/* Wishlist */}
              <button
                onClick={() => onToggleWishlist(product)}
                className={`p-3 rounded-xl border transition-colors ${
                  isWishlisted
                    ? 'bg-white text-black border-white'
                    : 'border-neutral-800 bg-neutral-900 text-neutral-400 hover:text-white'
                }`}
                title="Save to Wishlist"
              >
                <Heart className={`w-4 h-4 ${isWishlisted ? 'fill-current' : ''}`} />
              </button>
            </div>

            {/* Direct Buy Now Button */}
            <button
              onClick={() => onDirectBuyNow(buildCartItem())}
              disabled={isOutOfStock}
              className={`w-full py-3 px-5 rounded-xl font-mono text-xs uppercase tracking-widest font-bold flex items-center justify-center gap-2 transition-all ${
                isOutOfStock
                  ? 'bg-neutral-900 text-neutral-600 cursor-not-allowed'
                  : 'bg-white text-black hover:bg-neutral-200 shadow-[0_0_20px_rgba(255,255,255,0.15)]'
              }`}
            >
              <Zap className="w-3.5 h-3.5 fill-black" />
              Direct Checkout • ₹{(Number(product.price) * quantity).toLocaleString('en-IN')}
            </button>
          </div>

          {/* Client Reviews Section with 1-5 Star Ratings, Photos, Verified Badge & Reporting */}
          {reviewsData && reviewsData.totalReviews > 0 && (
            <div className="mb-6 p-4 bg-neutral-900/60 border border-neutral-800 rounded-xl space-y-3.5">
              <div className="flex items-center justify-between border-b border-neutral-800/80 pb-2.5">
                <div className="flex items-center gap-2">
                  <div className="flex items-center text-amber-400">
                    {[1, 2, 3, 4, 5].map(star => (
                      <Star
                        key={star}
                        className={`w-3.5 h-3.5 ${
                          star <= Math.round(reviewsData.averageRating)
                            ? 'fill-amber-400'
                            : 'text-neutral-700'
                        }`}
                      />
                    ))}
                  </div>
                  <span className="font-mono text-xs font-semibold text-white">
                    ⭐ {reviewsData.averageRating} / 5.0
                  </span>
                  <span className="text-[11px] font-mono text-neutral-400">
                    ({reviewsData.totalReviews} verified reviews)
                  </span>
                </div>
              </div>

              <div className="max-h-48 overflow-y-auto space-y-3 pr-1">
                {reviewsData.reviews.map(r => (
                  <div
                    key={r.id}
                    className="text-xs space-y-1.5 border-b border-neutral-800/60 pb-3 last:border-0"
                  >
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <span className="font-serif font-bold text-white text-[13px]">
                          {r.authorName || 'Atelier Patron'}
                        </span>
                        {r.verifiedPurchase && (
                          <span className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded text-[9px] font-mono bg-emerald-950/80 text-emerald-300 border border-emerald-800/70">
                            <CheckCircle className="w-2.5 h-2.5" />
                            Verified Purchase
                          </span>
                        )}
                      </div>

                      {/* 1-5 Star Visual */}
                      <div className="flex items-center text-amber-400">
                        {[1, 2, 3, 4, 5].map(s => (
                          <Star
                            key={s}
                            className={`w-3 h-3 ${s <= r.rating ? 'fill-amber-400' : 'text-neutral-700'}`}
                          />
                        ))}
                      </div>
                    </div>

                    {r.title && <p className="font-medium text-neutral-200">{r.title}</p>}
                    <p className="text-neutral-400 font-mono text-[11px]">"{r.comment}"</p>

                    {/* Customer Photo Upload Preview */}
                    {r.photoUrl && (
                      <div className="pt-1 flex items-center gap-2">
                        <a href={r.photoUrl} target="_blank" rel="noreferrer">
                          <img
                            src={r.photoUrl}
                            alt="Customer photo review"
                            className="w-14 h-14 object-cover rounded-lg border border-neutral-700 hover:border-amber-400 transition-colors"
                          />
                        </a>
                        <span className="text-[9px] font-mono text-neutral-500">
                          Customer Photo
                        </span>
                      </div>
                    )}

                    <div className="flex items-center justify-between pt-1 text-[10px] font-mono text-neutral-500">
                      <span>{new Date(r.createdAt).toLocaleDateString()}</span>

                      {reportSuccessId === r.id ? (
                        <span className="text-amber-400">✓ Flagged for review</span>
                      ) : (
                        <button
                          onClick={() => handleReportReview(r.id)}
                          className="hover:text-red-400 text-neutral-600 transition-colors flex items-center gap-1"
                          title="Report this review"
                        >
                          <Flag className="w-2.5 h-2.5" /> Report
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Guarantees */}
          <div className="border-t border-neutral-900 pt-4 space-y-2 text-[11px] font-mono text-neutral-500">
            <div className="flex items-center gap-2">
              <Truck className="w-3.5 h-3.5 text-neutral-400" />
              <span>Complimentary climate-neutral air express courier</span>
            </div>
            <div className="flex items-center gap-2">
              <RefreshCw className="w-3.5 h-3.5 text-neutral-400" />
              <span>7-Day concierge return & size exchange guarantee</span>
            </div>
            <div className="flex items-center gap-2">
              <ShieldCheck className="w-3.5 h-3.5 text-neutral-400" />
              <span>Certified 100% genuine Egyptian & Italian textiles</span>
            </div>
          </div>

          {/* Low Stock / Back-in-Stock Alert */}
          {!isOutOfStock && stock <= 5 && (
            <div className="mt-4 px-3 py-2 rounded-xl bg-amber-950/30 border border-amber-800/60 text-amber-300 text-xs font-mono">
              Low Stock Alert: Only {stock} left in {selectedSize || 'this variant'}.
            </div>
          )}

          {isOutOfStock && (
            <form
              onSubmit={handleSubscribeAlert}
              className="mt-4 p-3.5 rounded-xl bg-neutral-900/70 border border-neutral-800 space-y-2"
            >
              <label
                htmlFor="stock-alert-email"
                className="text-[11px] font-mono text-neutral-300 flex items-center gap-1.5"
              >
                <Bell className="w-3.5 h-3.5 text-amber-400" /> Notify me when back in stock
              </label>
              <div className="flex gap-2">
                <input
                  id="stock-alert-email"
                  type="email"
                  required
                  value={alertEmail}
                  onChange={e => setAlertEmail(e.target.value)}
                  placeholder="you@example.com"
                  className="flex-1 px-3 py-1.5 rounded-lg bg-black border border-neutral-800 text-xs text-white"
                />
                <button
                  type="submit"
                  className="px-3 py-1.5 rounded-lg bg-white text-black text-xs font-mono font-bold"
                >
                  Notify
                </button>
              </div>
              {alertMsg && <p className="text-[11px] font-mono text-emerald-400">{alertMsg}</p>}
            </form>
          )}

          {/* PIN Delivery Estimate */}
          <div className="mt-4 pt-4 border-t border-neutral-900 space-y-2">
            <label
              htmlFor="detail-pin"
              className="text-[10px] font-mono uppercase tracking-widest text-neutral-400 block"
            >
              Check Delivery Estimate by PIN
            </label>
            <div className="flex gap-2">
              <input
                id="detail-pin"
                type="text"
                maxLength={6}
                value={pinInput}
                onChange={e => setPinInput(e.target.value.replace(/\D/g, ''))}
                placeholder="400001"
                className="w-32 px-3 py-1.5 rounded-lg bg-neutral-900 border border-neutral-800 text-xs text-white font-mono"
              />
              <button
                type="button"
                onClick={handleCheckPin}
                className="px-3 py-1.5 rounded-lg border border-neutral-700 text-xs font-mono text-neutral-200 hover:border-white"
              >
                Check
              </button>
            </div>
            {pinErr && <p className="text-[11px] font-mono text-red-400">{pinErr}</p>}
            {pinEstimate && (
              <p className="text-[11px] font-mono text-emerald-400">
                {pinEstimate.estimatedWindow} ({pinEstimate.zone}) · COD Available
              </p>
            )}
          </div>

          {/* Related Products */}
          {relatedProducts.length > 0 && (
            <div className="mt-5 pt-4 border-t border-neutral-900 space-y-2.5">
              <p className="text-[10px] font-mono uppercase tracking-widest text-neutral-400">
                Related Creations
              </p>
              <div className="grid grid-cols-2 gap-2">
                {relatedProducts.map(rel => (
                  <button
                    key={rel.id}
                    type="button"
                    onClick={() => onSelectProduct && onSelectProduct(rel)}
                    className="flex items-center gap-2 p-2 rounded-xl bg-neutral-900/60 border border-neutral-800 hover:border-neutral-600 text-left transition-colors"
                  >
                    <img
                      src={rel.imageUrl}
                      alt={rel.name}
                      className="w-10 h-12 object-cover rounded"
                    />
                    <div className="min-w-0">
                      <p className="text-xs font-serif text-white truncate">{rel.name}</p>
                      <p className="text-[10px] font-mono text-neutral-400">
                        ₹{Number(rel.price).toLocaleString('en-IN')}
                      </p>
                    </div>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
