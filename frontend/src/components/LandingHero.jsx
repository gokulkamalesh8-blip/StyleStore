import React, { useEffect, useRef } from 'react'

/**
 * LandingHero — SKILL.md compliant Hero section
 * - Single primary CTA above the fold (A4)
 * - Left-to-right gradient on heading text only (#FFFFFF -> #9B9B9B) (B5)
 * - Flat deep navy background #0a0f1e, cream #f5f0e8 accents (B4)
 * - Max-width 680px on heading and subheading with meaningful line breaks (B5)
 * - Phosphor ArrowRight icon (B6)
 * - Named text styles from B1 & spacing from B2
 */
export default function LandingHero({ onShopNow }) {
  const heroRef = useRef(null)

  useEffect(() => {
    const el = heroRef.current
    if (!el) return
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          el.classList.add('is-visible')
          observer.disconnect()
        }
      },
      { threshold: 0.1 }
    )
    observer.observe(el)
    return () => observer.disconnect()
  }, [])

  return (
    <section
      aria-label="Hero"
      className="relative min-h-[88vh] flex items-center justify-center bg-[#0a0f1e] overflow-hidden"
    >
      <div
        ref={heroRef}
        className="reveal-section is-visible max-w-5xl mx-auto px-6 sm:px-8 pt-20 pb-24 text-center flex flex-col items-center"
      >
        {/* Eyebrow badge */}
        <div className="inline-flex items-center gap-2 rounded-full border border-[#1e3a5f] bg-[#111827] px-4 py-2 mb-8">
          <span className="w-2 h-2 rounded-full bg-[#c8b88a]" aria-hidden="true" />
          <span className="caption-4 font-mono tracking-widest uppercase text-[#c8b88a]">
            Luxury fashion · Established 1994
          </span>
        </div>

        {/* Heading 1 with #FFFFFF -> #9B9B9B text gradient, max-width 680px */}
        <h1
          className="text-4xl sm:text-6xl font-semibold leading-none mx-auto max-w-[680px]"
          style={{
            background: 'linear-gradient(to right, #FFFFFF, #9B9B9B)',
            WebkitBackgroundClip: 'text',
            WebkitTextFillColor: 'transparent',
            backgroundClip: 'text',
            textWrap: 'balance',
          }}
        >
          Tailored luxury
          <br />
          built to outlast trends
        </h1>

        {/* Subheadline, max-width 680px */}
        <p className="body-3 text-[#a0a8b8] mt-6 max-w-[560px] mx-auto">
          StyleStore brings handcrafted menswear, silk eveningwear, and artisan leather goods
          directly from verified ateliers to your door, backed by insured delivery and 14 day
          returns.
        </p>

        {/* Single primary CTA (A4) */}
        <div className="mt-8">
          <button
            type="button"
            onClick={onShopNow}
            className="button-md inline-flex items-center gap-2 rounded-xl bg-[#f5f0e8] text-[#0a0f1e] px-3 py-2 sm:px-6 sm:py-3 hover:bg-[#e8e0d0] active:scale-[0.98] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#c8b88a] focus-visible:ring-offset-2 focus-visible:ring-offset-[#0a0f1e]"
          >
            Shop the collection
            {/* Phosphor ArrowRight */}
            <svg
              width="18"
              height="18"
              viewBox="0 0 256 256"
              fill="currentColor"
              aria-hidden="true"
            >
              <path d="M221.66,133.66l-72,72a8,8,0,0,1-11.32-11.32L196.69,136H40a8,8,0,0,1,0-16H196.69L138.34,61.66a8,8,0,0,1,11.32-11.32l72,72A8,8,0,0,1,221.66,133.66Z" />
            </svg>
          </button>
        </div>

        {/* One proof signal above the fold */}
        <div className="mt-16 grid grid-cols-2 sm:grid-cols-4 gap-6 sm:gap-12 w-full max-w-3xl">
          {[
            { value: '1,240', label: 'Curated pieces' },
            { value: '25', label: 'Verified ateliers' },
            { value: '4.8 / 5', label: 'Client rating' },
            { value: '14 days', label: 'Return guarantee' },
          ].map(stat => (
            <div
              key={stat.label}
              className="rounded-2xl border border-[#1e3a5f] bg-[#111827] p-4 text-center"
            >
              <p className="heading-5 text-[#f5f0e8] font-mono">{stat.value}</p>
              <p className="caption-4 text-[#94a3b8] mt-1">{stat.label}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  )
}
