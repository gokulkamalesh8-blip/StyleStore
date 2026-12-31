import { useRef, useState } from 'react'
import { useCart } from '../context/CartContext'

const DEFAULT_SIZES = ['S', 'M', 'L', 'XL']
const DEFAULT_COLORS = ['Original', 'Sand', 'Brown']

const FALLBACK_PRODUCTS = [
  {
    id: 'fieldhouse-1',
    name: 'Tailored Linen Trench',
    price: 12499,
    description:
      'Relaxed single-breasted trench cut from breathable European linen-cotton twill with horn buttons and storm flap.',
    imageUrl:
      'https://images.unsplash.com/photo-1591047139829-d91aecb6caea?auto=format&fit=crop&w=900&q=80',
    availableSizes: DEFAULT_SIZES,
    availableColors: DEFAULT_COLORS,
  },
  {
    id: 'fieldhouse-2',
    name: 'Double-Breasted Wool Coat',
    price: 16999,
    description:
      'Structured Italian virgin wool overcoat with peak lapels, welt pockets, and a clean architectural drape.',
    imageUrl:
      'https://images.unsplash.com/photo-1539533018447-63fcce2678e3?auto=format&fit=crop&w=900&q=80',
    availableSizes: DEFAULT_SIZES,
    availableColors: DEFAULT_COLORS,
  },
  {
    id: 'fieldhouse-3',
    name: 'Structured Cashmere Blazer',
    price: 14499,
    description:
      'Softly padded shoulder blazer in brushed cashmere-wool blend, finished with a half-canvas front for effortless poise.',
    imageUrl:
      'https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=900&q=80',
    availableSizes: DEFAULT_SIZES,
    availableColors: DEFAULT_COLORS,
  },
  {
    id: 'fieldhouse-4',
    name: 'Pleated Silk Midi Dress',
    price: 9999,
    description:
      'Fluid mulberry silk midi silhouette with knife-pleated skirt movement and a minimalist waist tie.',
    imageUrl:
      'https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=format&fit=crop&w=900&q=80',
    availableSizes: DEFAULT_SIZES,
    availableColors: DEFAULT_COLORS,
  },
]

export default function FieldhouseShowcase({
  products = [],
  onOpenCart,
  onSelectProduct,
  fullHeight = false,
}) {
  const { add, itemCount } = useCart()
  const [mode, setMode] = useState('stage') // 'stage' | 'rail'
  const [at, setAt] = useState(0)
  const [textOut, setTextOut] = useState(false)
  const [busy, setBusy] = useState(false)
  const [size, setSize] = useState(DEFAULT_SIZES[0])
  const [color, setColor] = useState(DEFAULT_COLORS[0])
  const [adding, setAdding] = useState(false)
  const [msg, setMsg] = useState('')
  const pointerX = useRef(null)

  const sourceProducts =
    Array.isArray(products) && products.length > 0 ? products : FALLBACK_PRODUCTS
  const items = sourceProducts.slice(0, 12)
  const active = items[at] || null
  const sizes = active?.availableSizes?.length > 0 ? active.availableSizes : DEFAULT_SIZES
  const colors = active?.availableColors?.length > 0 ? active.availableColors : DEFAULT_COLORS

  const resolvedSize = sizes.includes(size) ? size : sizes[0]
  const resolvedColor = colors.includes(color) ? color : colors[0]

  if (items.length === 0) return null

  const go = nextIndex => {
    if (busy || items.length === 0) return
    const reduced =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches

    const target = (nextIndex + items.length) % items.length
    const nextItem = items[target]
    const nextSizes = nextItem?.availableSizes?.length > 0 ? nextItem.availableSizes : DEFAULT_SIZES
    const nextColors =
      nextItem?.availableColors?.length > 0 ? nextItem.availableColors : DEFAULT_COLORS

    if (reduced) {
      setAt(target)
      setSize(nextSizes[0])
      setColor(nextColors[0])
      setMsg('')
      return
    }

    setBusy(true)
    setTextOut(true)
    setTimeout(() => {
      setAt(target)
      setSize(nextSizes[0])
      setColor(nextColors[0])
      setMsg('')
      setTextOut(false)
    }, 250)
    setTimeout(() => setBusy(false), 600)
  }

  const handleAdd = async () => {
    if (!active) return
    setAdding(true)
    setMsg('')
    try {
      await add({ product: active, size: resolvedSize, colour: resolvedColor, quantity: 1 })
      if (onOpenCart) onOpenCart()
    } catch {
      setMsg("Couldn't add the item. Check your connection and try again.")
    } finally {
      setAdding(false)
    }
  }

  return (
    <section
      aria-label="Fieldhouse Editorial Showcase"
      style={{
        background: '#fffdf6',
        color: '#1d1a16',
        fontFamily: 'system-ui, sans-serif',
      }}
      className="border-y border-[#1d1a16]/10"
    >
      {/* Fieldhouse Top Bar */}
      <div className="flex items-center justify-between px-6 py-3.5 h-[60px] border-b border-[#1d1a16]/10">
        <span
          style={{ fontFamily: 'Georgia, serif', fontStyle: 'italic' }}
          className="font-bold text-lg sm:text-xl tracking-tight text-[#1d1a16]"
        >
          StyleStore · Fieldhouse
        </span>
        <div className="flex items-center gap-5 text-[15px] font-semibold">
          <button
            type="button"
            onClick={() => setMode(mode === 'rail' ? 'stage' : 'rail')}
            className="hover:underline cursor-pointer"
          >
            {mode === 'rail' ? 'Stage View' : 'Collections'}
          </button>
          {onOpenCart && (
            <button type="button" onClick={onOpenCart} className="hover:underline cursor-pointer">
              Cart ({itemCount})
            </button>
          )}
        </div>
      </div>

      {/* Stage + Info Split View */}
      {mode === 'stage' && (
        <div
          className="grid grid-cols-1 md:grid-cols-[3fr_2fr]"
          style={{
            minHeight: fullHeight ? 'calc(100vh - 60px)' : '560px',
            height: fullHeight ? 'calc(100vh - 60px)' : '72vh',
          }}
        >
          {/* Left Stage */}
          <div
            className="relative overflow-hidden select-none min-h-[360px]"
            style={{ touchAction: 'pan-y', background: '#fffdf6' }}
            onPointerDown={e => {
              pointerX.current = e.clientX
            }}
            onPointerUp={e => {
              if (pointerX.current !== null && Math.abs(e.clientX - pointerX.current) > 50) {
                go(at + (e.clientX < pointerX.current ? 1 : -1))
              }
              pointerX.current = null
            }}
          >
            <button
              type="button"
              onClick={() => go(at - 1)}
              className="absolute top-[18%] left-0 z-[2] px-5 py-3 font-bold text-[#1d1a16] hover:opacity-70 cursor-pointer"
            >
              Prev
            </button>
            <button
              type="button"
              onClick={() => go(at + 1)}
              className="absolute top-[18%] right-0 z-[2] px-5 py-3 font-bold text-[#1d1a16] hover:opacity-70 cursor-pointer"
            >
              Next
            </button>

            {items.map((p, i) => {
              const n = items.length
              const k = (i - at + n) % n
              const [left, height, opacity] =
                k === 0
                  ? ['50%', 92, 1]
                  : k === 1
                    ? ['20%', 48, 0.9]
                    : k === 2
                      ? ['7%', 42, 0.8]
                      : ['-20%', 40, 0]
              return (
                <img
                  key={p.id}
                  src={p.imageUrl || p.image}
                  alt={p.name}
                  draggable={false}
                  style={{
                    position: 'absolute',
                    bottom: 0,
                    left,
                    height: `${height}%`,
                    opacity,
                    transform: 'translateX(-50%)',
                    zIndex: k === 0 ? 1 : 0,
                    mixBlendMode: 'multiply',
                    transition: 'all 0.6s cubic-bezier(0.6, 0, 0.2, 1)',
                    objectFit: 'contain',
                    maxWidth: 'none',
                    pointerEvents: 'none',
                  }}
                />
              )
            })}
          </div>

          {/* Right Info Panel */}
          <div className="flex flex-col bg-white min-w-0 border-l border-[#1d1a16]/10">
            <div
              className="flex-1 px-8 py-6 overflow-auto"
              style={{
                transition: 'opacity 0.25s, transform 0.25s',
                opacity: textOut ? 0 : 1,
                transform: textOut ? 'translateX(30px)' : 'translateX(0)',
              }}
            >
              {active && (
                <>
                  <h2 className="text-2xl sm:text-[34px] leading-[1.1] uppercase font-bold my-2 text-[#1d1a16]">
                    {active.name}
                  </h2>
                  <p className="text-xl font-semibold mb-4 text-[#1d1a16]">
                    ₹{Number(active.price || 0).toLocaleString('en-IN')}
                  </p>

                  <p className="text-sm font-medium mb-2 text-[#1d1a16]">Size</p>
                  <div className="flex flex-wrap gap-2 mb-4">
                    {sizes.map(s => (
                      <button
                        key={s}
                        type="button"
                        aria-pressed={resolvedSize === s}
                        onClick={() => setSize(s)}
                        className={`min-w-[40px] h-10 px-2.5 text-sm cursor-pointer transition ${
                          resolvedSize === s
                            ? 'border-2 border-[#1d1a16] font-bold'
                            : 'border border-[#bbb] font-normal'
                        }`}
                      >
                        {s}
                      </button>
                    ))}
                  </div>

                  <p className="text-sm font-medium mb-2 text-[#1d1a16]">Colour</p>
                  <div className="flex flex-wrap gap-2 mb-4">
                    {colors.map(c => (
                      <button
                        key={c}
                        type="button"
                        aria-pressed={resolvedColor === c}
                        onClick={() => setColor(c)}
                        className={`min-w-[40px] h-10 px-3 text-sm cursor-pointer transition ${
                          resolvedColor === c
                            ? 'border-2 border-[#1d1a16] font-bold'
                            : 'border border-[#bbb] font-normal'
                        }`}
                      >
                        {c}
                      </button>
                    ))}
                  </div>

                  <p className="text-[15px] text-[#1d1a16]/80 leading-relaxed mb-3">
                    {active.description}
                  </p>

                  {onSelectProduct && (
                    <button
                      type="button"
                      onClick={() => onSelectProduct(active)}
                      className="text-xs underline text-[#94591a] hover:opacity-80 cursor-pointer"
                    >
                      View full gallery &amp; details
                    </button>
                  )}

                  {msg && (
                    <p role="alert" className="mt-3 text-sm text-[#a12]">
                      {msg}
                    </p>
                  )}
                </>
              )}
            </div>

            <button
              type="button"
              disabled={adding || !active}
              onClick={handleAdd}
              style={{ background: '#94591a', color: '#fff' }}
              className="w-full py-5 font-bold text-[15px] hover:opacity-95 disabled:opacity-60 transition cursor-pointer sticky bottom-0 md:static"
            >
              {adding ? 'Adding...' : 'Add to cart'}
            </button>
          </div>
        </div>
      )}

      {/* Horizontal Expanding Collections Rail */}
      {mode === 'rail' && (
        <div className="overflow-x-auto bg-[#fffdf6]">
          <div
            className="flex w-max mx-auto px-12 sm:px-24 pt-12 pb-10"
            role="list"
            aria-label="Garment Rail"
          >
            {items.map((p, i) => (
              <button
                key={p.id}
                type="button"
                role="listitem"
                onClick={() => {
                  setMode('stage')
                  go(i)
                }}
                style={{
                  borderTop: '4px solid #a9a19a',
                  transition: 'width 0.45s',
                }}
                className="w-[60px] hover:w-[210px] focus-visible:w-[210px] h-[340px] p-0 overflow-hidden shrink-0 cursor-pointer bg-transparent"
                title={p.name}
              >
                <img
                  src={p.imageUrl || p.image}
                  alt={p.name}
                  className="h-full w-auto max-w-none object-cover"
                  style={{ mixBlendMode: 'multiply' }}
                />
              </button>
            ))}
          </div>
        </div>
      )}
    </section>
  )
}
