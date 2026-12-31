import { useState, useCallback } from 'react'

/**
 * Reusable 3D perspective tilt hook.
 * Computes pointer-relative rotateX/rotateY (degrees) and specular glare coordinates,
 * respecting prefers-reduced-motion for accessibility.
 */
export function useTilt3D({ maxTilt = 8, scale = 1.02 } = {}) {
  const [tilt, setTilt] = useState({
    rotateX: 0,
    rotateY: 0,
    active: false,
    glareX: 50,
    glareY: 50,
  })

  const prefersReducedMotion =
    typeof window !== 'undefined' &&
    typeof window.matchMedia === 'function' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches

  const onMouseMove = useCallback(
    e => {
      if (prefersReducedMotion) return
      const rect = e.currentTarget.getBoundingClientRect()
      if (!rect.width || !rect.height) return
      const relX = (e.clientX - rect.left) / rect.width
      const relY = (e.clientY - rect.top) / rect.height
      // Positive rotateX tilts top edge back; positive rotateY turns right edge back
      const rotateY = (relX - 0.5) * 2 * maxTilt
      const rotateX = (0.5 - relY) * 2 * maxTilt
      setTilt({
        rotateX: Number(rotateX.toFixed(2)),
        rotateY: Number(rotateY.toFixed(2)),
        active: true,
        glareX: Math.round(relX * 100),
        glareY: Math.round(relY * 100),
      })
    },
    [maxTilt, prefersReducedMotion]
  )

  const onMouseLeave = useCallback(() => {
    setTilt({ rotateX: 0, rotateY: 0, active: false, glareX: 50, glareY: 50 })
  }, [])

  const cardStyle = prefersReducedMotion
    ? {}
    : {
        transformStyle: 'preserve-3d',
        transform: `rotateX(${tilt.rotateX}deg) rotateY(${tilt.rotateY}deg) scale(${tilt.active ? scale : 1})`,
        transition: tilt.active
          ? 'transform 120ms cubic-bezier(0.22, 1, 0.36, 1)'
          : 'transform 450ms cubic-bezier(0.22, 1, 0.36, 1)',
      }

  return { tilt, cardStyle, onMouseMove, onMouseLeave }
}
