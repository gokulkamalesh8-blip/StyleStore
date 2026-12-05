import { useEffect } from 'react'

const FOCUSABLE =
  'a[href], button:not([disabled]), textarea:not([disabled]), input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])'

/**
 * Traps keyboard focus inside an open modal/drawer and closes on Escape.
 */
export function useModalFocusTrap(isOpen, containerRef, onClose) {
  useEffect(() => {
    if (!isOpen) return
    const previousFocus = document.activeElement
    const container = containerRef?.current

    if (container) {
      const first = container.querySelector(FOCUSABLE)
      if (first && typeof first.focus === 'function') {
        first.focus()
      }
    }

    const handleKeyDown = e => {
      if (e.key === 'Escape') {
        onClose?.()
        return
      }
      if (e.key !== 'Tab' || !container) return
      const nodes = Array.from(container.querySelectorAll(FOCUSABLE))
      if (nodes.length === 0) return
      const first = nodes[0]
      const last = nodes[nodes.length - 1]
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault()
        last.focus()
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault()
        first.focus()
      }
    }

    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      if (previousFocus && typeof previousFocus.focus === 'function') {
        previousFocus.focus()
      }
    }
  }, [isOpen, containerRef, onClose])
}
