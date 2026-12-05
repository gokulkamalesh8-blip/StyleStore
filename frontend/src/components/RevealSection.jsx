import React, { useEffect, useRef } from 'react'

/**
 * RevealSection — B7 Scroll Reveal wrapper
 * Uses IntersectionObserver to reveal each section once on scroll.
 */
export default function RevealSection({ children, className = '', id }) {
  const ref = useRef(null)

  useEffect(() => {
    const el = ref.current
    if (!el) return
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          el.classList.add('is-visible')
          observer.disconnect()
        }
      },
      { threshold: 0.08 }
    )
    observer.observe(el)
    return () => observer.disconnect()
  }, [])

  return (
    <div id={id} ref={ref} className={`reveal-section ${className}`}>
      {children}
    </div>
  )
}
