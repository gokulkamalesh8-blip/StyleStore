import React, { useEffect, useRef } from 'react'

/**
 * TaglineReveal — B11 mandatory section
 * Minimum two lines, Heading 2 scale, max-width 680px.
 * Words transition from ~30% opacity to full #f5f0e8 one at a time on scroll.
 * Scroll listener throttled through requestAnimationFrame.
 * Respects prefers-reduced-motion.
 */

const TAGLINE_LINES = ['Crafted for those who choose', 'lasting quality over', 'everything else.']

export default function TaglineReveal() {
  const wordRefs = useRef([])
  const rafRef = useRef(null)

  const words = TAGLINE_LINES.flatMap((line, li) => {
    const parts = line.split(' ')
    return parts.map((word, wi) => ({
      word,
      key: `${li}-${wi}`,
      isLineEnd: wi === parts.length - 1 && li < TAGLINE_LINES.length - 1,
    }))
  })

  useEffect(() => {
    const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (prefersReduced) {
      wordRefs.current.forEach(el => {
        if (el) {
          el.style.opacity = '1'
          el.style.color = '#f5f0e8'
        }
      })
      return
    }

    const onScroll = () => {
      if (rafRef.current) return
      rafRef.current = requestAnimationFrame(() => {
        rafRef.current = null
        const triggerLine = window.innerHeight * 0.78
        wordRefs.current.forEach((el, idx) => {
          if (!el) return
          const rect = el.getBoundingClientRect()
          if (rect.top < triggerLine - idx * 4) {
            el.style.opacity = '1'
            el.style.color = '#f5f0e8'
          }
        })
      })
    }

    window.addEventListener('scroll', onScroll, { passive: true })
    onScroll()
    return () => {
      window.removeEventListener('scroll', onScroll)
      if (rafRef.current) cancelAnimationFrame(rafRef.current)
    }
  }, [])

  return (
    <section
      aria-label="Brand promise"
      className="bg-[#111827] py-24 px-6 sm:px-8 flex items-center justify-center"
    >
      <div className="max-w-[680px] mx-auto text-center">
        <p className="caption-3 font-mono tracking-widest uppercase text-[#c8b88a] mb-6">
          The StyleStore promise
        </p>

        <h2
          className="text-3xl sm:text-5xl font-semibold leading-tight"
          aria-label={TAGLINE_LINES.join(' ')}
        >
          {words.map(({ word, key, isLineEnd }, i) => (
            <React.Fragment key={key}>
              <span
                ref={el => {
                  wordRefs.current[i] = el
                }}
                className="inline-block transition-all duration-500 ease-[cubic-bezier(0.22,1,0.36,1)]"
                style={{
                  color: '#f5f0e8',
                  opacity: 0.28,
                }}
              >
                {word}
              </span>
              {isLineEnd ? <br /> : ' '}
            </React.Fragment>
          ))}
        </h2>

        <p className="body-3 text-[#94a3b8] mt-8 max-w-[520px] mx-auto">
          Every garment on StyleStore is sourced from verified ateliers and passes a twelve step
          quality inspection before it reaches your wardrobe.
        </p>
      </div>
    </section>
  )
}
