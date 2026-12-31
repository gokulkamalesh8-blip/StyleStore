import { useState } from 'react'
import { motion, AnimatePresence, useReducedMotion } from 'framer-motion'
import { RotateCw, ShoppingBag, X } from 'lucide-react'
import { useCart } from '../context/CartContext'

const SIZES = ['XS', 'S', 'M', 'L', 'XL']

export default function EditorialRackShowcase({ products = [], onSelectProduct }) {
  const { addToCart } = useCart()
  const prefersReducedMotion = useReducedMotion()
  const [activeProduct, setActiveProduct] = useState(null)
  const [selectedSize, setSelectedSize] = useState('M')
  const [flipped, setFlipped] = useState(false)

  const rackItems = products.slice(0, 8)
  if (rackItems.length === 0) return null

  const handleOpen = product => {
    setActiveProduct(product)
    setSelectedSize('M')
    setFlipped(false)
  }

  const handleAddToCart = () => {
    if (!activeProduct) return
    addToCart(activeProduct, selectedSize, 1)
    setActiveProduct(null)
  }

  return (
    <section className="bg-[#f5f5f3] text-[#111111] py-14 border-y border-black/10">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col sm:flex-row sm:items-end justify-between mb-8 gap-2">
          <div>
            <p className="text-[11px] uppercase tracking-[0.22em] text-neutral-500 font-medium">
              New Collection · Studio Rack
            </p>
            <h2 className="text-2xl sm:text-3xl font-semibold tracking-tight mt-1">
              Interactive Garment Rack
            </h2>
          </div>
          <p className="text-xs text-neutral-500">
            Hover to inspect · Click any piece for 3D view &amp; quick add
          </p>
        </div>

        {/* Horizontal Hanging Rack */}
        <div className="relative pt-4 pb-6 overflow-x-auto">
          {/* Metallic Rack Rod */}
          <div className="h-[3px] w-full bg-gradient-to-r from-neutral-300 via-neutral-500 to-neutral-300 rounded-full mb-0" />

          <div className="flex items-start justify-between gap-5 min-w-[720px] px-2">
            {rackItems.map((item, idx) => (
              <motion.button
                key={item.id}
                type="button"
                onClick={() => handleOpen(item)}
                initial={prefersReducedMotion ? false : { opacity: 0, y: 16 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true, amount: 0.2 }}
                transition={{ duration: 0.4, delay: idx * 0.05, ease: [0.22, 1, 0.36, 1] }}
                whileHover={
                  prefersReducedMotion ? undefined : { y: -4, rotate: idx % 2 === 0 ? -1.2 : 1.2 }
                }
                className="group flex flex-col items-center flex-1 text-left focus:outline-none"
              >
                {/* Hanger Hook */}
                <div className="w-[2px] h-5 bg-neutral-400 group-hover:bg-black transition-colors" />
                <div className="w-8 h-3 border-t-2 border-x-2 border-neutral-400 group-hover:border-black rounded-t-full -mt-0.5 transition-colors" />

                {/* Hanging Garment Card */}
                <div className="w-full aspect-[3/4] bg-white rounded-xl overflow-hidden shadow-sm border border-black/5 transition-all duration-300 group-hover:-translate-y-1 group-hover:scale-[1.04] group-hover:shadow-xl">
                  <img
                    src={item.imageUrl || item.image}
                    alt={item.name}
                    loading="lazy"
                    className="w-full h-full object-cover object-top"
                  />
                </div>

                <span className="mt-3 text-xs font-medium text-neutral-800 line-clamp-1 group-hover:text-black">
                  {item.name}
                </span>
                <span className="text-[11px] text-neutral-500">
                  ₹{Number(item.price || 0).toLocaleString('en-IN')}
                </span>
              </motion.button>
            ))}
          </div>
        </div>
      </div>

      {/* 3D Flip Quick-View Modal */}
      <AnimatePresence>
        {activeProduct && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 bg-black/55 backdrop-blur-sm flex items-center justify-center p-4"
          >
            <motion.div
              initial={prefersReducedMotion ? false : { opacity: 0, scale: 0.94, y: 12 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.96, y: 8 }}
              transition={{ type: 'spring', stiffness: 320, damping: 28 }}
              className="bg-[#f7f7f5] text-[#111111] rounded-2xl max-w-3xl w-full overflow-hidden shadow-2xl border border-black/10 grid grid-cols-1 md:grid-cols-2 relative"
            >
              <button
                type="button"
                onClick={() => setActiveProduct(null)}
                aria-label="Close"
                className="absolute top-4 right-4 z-10 p-2 rounded-full bg-white/80 hover:bg-white text-black shadow-sm"
              >
                <X className="w-4 h-4" />
              </button>

              {/* 3D Rotating Garment Preview */}
              <div
                className="bg-white p-6 flex flex-col items-center justify-center relative"
                style={{ perspective: '1000px' }}
              >
                <div
                  className="w-full aspect-[3/4] relative transition-transform duration-700"
                  style={{
                    transformStyle: 'preserve-3d',
                    transform: flipped ? 'rotateY(180deg)' : 'rotateY(0deg)',
                  }}
                >
                  {/* Front */}
                  <img
                    src={activeProduct.imageUrl || activeProduct.image}
                    alt={activeProduct.name}
                    className="w-full h-full object-cover rounded-xl"
                    style={{ backfaceVisibility: 'hidden' }}
                  />
                  {/* Back / Alternate */}
                  <img
                    src={
                      activeProduct.images?.[1]?.imageUrl ||
                      activeProduct.imageUrl ||
                      activeProduct.image
                    }
                    alt={`${activeProduct.name} alternate`}
                    className="w-full h-full object-cover rounded-xl absolute inset-0"
                    style={{ backfaceVisibility: 'hidden', transform: 'rotateY(180deg)' }}
                  />
                </div>

                <button
                  type="button"
                  onClick={() => setFlipped(f => !f)}
                  className="mt-4 inline-flex items-center gap-1.5 text-xs font-medium px-3 py-1.5 rounded-full border border-black/15 hover:bg-black hover:text-white transition-colors"
                >
                  <RotateCw className="w-3.5 h-3.5" /> {flipped ? 'View Front' : 'Flip 3D View'}
                </button>
              </div>

              {/* Product Details & Size Selector */}
              <div className="p-8 flex flex-col justify-between">
                <div>
                  <p className="text-[11px] uppercase tracking-[0.2em] text-neutral-500">
                    {activeProduct.category || 'Collection'}
                  </p>
                  <h3 className="text-2xl font-semibold mt-1">{activeProduct.name}</h3>
                  <p className="text-lg font-medium mt-2">
                    ₹{Number(activeProduct.price || 0).toLocaleString('en-IN')}
                  </p>
                  <p className="text-sm text-neutral-600 mt-4 line-clamp-3">
                    {activeProduct.description}
                  </p>

                  <div className="mt-6">
                    <p className="text-xs font-medium uppercase tracking-wider text-neutral-500 mb-2">
                      Size
                    </p>
                    <div className="flex gap-2">
                      {SIZES.map(s => (
                        <button
                          key={s}
                          type="button"
                          onClick={() => setSelectedSize(s)}
                          className={`w-10 h-10 rounded-full text-xs font-medium border transition ${
                            selectedSize === s
                              ? 'bg-black text-white border-black'
                              : 'bg-white text-black border-black/15 hover:border-black'
                          }`}
                        >
                          {s}
                        </button>
                      ))}
                    </div>
                  </div>
                </div>

                <div className="mt-8 space-y-2">
                  <button
                    type="button"
                    onClick={handleAddToCart}
                    className="w-full py-3.5 rounded-full bg-black text-white text-sm font-medium hover:bg-neutral-800 transition flex items-center justify-center gap-2"
                  >
                    <ShoppingBag className="w-4 h-4" /> Add to cart
                  </button>
                  {onSelectProduct && (
                    <button
                      type="button"
                      onClick={() => {
                        const p = activeProduct
                        setActiveProduct(null)
                        onSelectProduct(p)
                      }}
                      className="w-full py-2 text-xs text-neutral-600 hover:text-black underline"
                    >
                      Open full product details
                    </button>
                  )}
                </div>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </section>
  )
}
