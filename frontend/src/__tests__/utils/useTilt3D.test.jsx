import { describe, it, expect } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { useTilt3D } from '../../lib/useTilt3D'

function TiltHarness() {
  const { tilt, cardStyle, onMouseMove, onMouseLeave } = useTilt3D({ maxTilt: 10 })
  return (
    <div
      data-testid="tilt-box"
      style={cardStyle}
      onMouseMove={onMouseMove}
      onMouseLeave={onMouseLeave}
    >
      {tilt.rotateX},{tilt.rotateY}
    </div>
  )
}

describe('useTilt3D', () => {
  it('computes 3D rotateX/rotateY on pointer move and resets on leave', () => {
    render(<TiltHarness />)
    const box = screen.getByTestId('tilt-box')
    box.getBoundingClientRect = () => ({ left: 0, top: 0, width: 200, height: 200 })

    fireEvent.mouseMove(box, { clientX: 200, clientY: 0 })
    expect(box.textContent).toBe('10,10')

    fireEvent.mouseLeave(box)
    expect(box.textContent).toBe('0,0')
  })
})
