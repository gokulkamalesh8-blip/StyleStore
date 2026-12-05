import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

vi.mock('framer-motion', () => ({
  motion: {
    div: ({ children, ...rest }) => <div {...rest}>{children}</div>,
    button: ({ children, ...rest }) => <button {...rest}>{children}</button>,
  },
  AnimatePresence: ({ children }) => children,
}))

const mockLogin = vi.fn()
const mockRegister = vi.fn()

vi.mock('../../context/AuthContext', () => ({
  useAuth: () => ({
    login: mockLogin,
    register: mockRegister,
  }),
}))

vi.mock('../../lib/api', () => ({
  api: vi.fn(),
}))

import { api } from '../../lib/api'
import AuthModal from '../../components/AuthModal'

describe('AuthModal', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('does not render when open is false', () => {
    render(<AuthModal open={false} onClose={vi.fn()} />)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('renders login form by default when open is true', () => {
    render(<AuthModal open={true} onClose={vi.fn()} />)
    expect(screen.getByRole('heading', { name: /sign in to stylestore/i })).toBeInTheDocument()
    expect(screen.getByLabelText(/email address/i)).toBeInTheDocument()
    expect(screen.getByLabelText(/password/i)).toBeInTheDocument()
  })

  it('switches to register form when Register tab clicked', async () => {
    render(<AuthModal open={true} onClose={vi.fn()} />)
    await userEvent.click(screen.getByRole('button', { name: /^register$/i }))
    expect(screen.getByRole('heading', { name: /create your account/i })).toBeInTheDocument()
    expect(screen.getByLabelText(/full name/i)).toBeInTheDocument()
  })

  it('calls login and closes modal on valid submission', async () => {
    mockLogin.mockResolvedValueOnce({ id: 1, name: 'Test User', role: 'ROLE_CUSTOMER' })
    const onClose = vi.fn()
    render(<AuthModal open={true} onClose={onClose} />)

    await userEvent.type(screen.getByLabelText(/email address/i), 'test@stylestore.com')
    await userEvent.type(screen.getByLabelText(/password/i), 'Password1@')
    const submitBtns = screen.getAllByRole('button', { name: /^sign in$/i })
    await userEvent.click(submitBtns[submitBtns.length - 1])

    await waitFor(() => expect(mockLogin).toHaveBeenCalledWith('test@stylestore.com', 'Password1@'))
    await waitFor(() => expect(onClose).toHaveBeenCalled())
  })

  it('shows error banner when login rejects', async () => {
    mockLogin.mockRejectedValueOnce(new Error('Invalid email or password'))
    render(<AuthModal open={true} onClose={vi.fn()} />)

    await userEvent.type(screen.getByLabelText(/email address/i), 'bad@stylestore.com')
    await userEvent.type(screen.getByLabelText(/password/i), 'wrongpass')
    const submitBtns = screen.getAllByRole('button', { name: /sign in/i })
    await userEvent.click(submitBtns[submitBtns.length - 1])

    await waitFor(() => {
      expect(screen.getByText(/invalid email or password/i)).toBeInTheDocument()
    })
  })

  it('submits forgot password flow and renders confirmation message', async () => {
    api.mockResolvedValueOnce({ message: 'Sent' })
    render(<AuthModal open={true} onClose={vi.fn()} />)

    await userEvent.click(screen.getByRole('button', { name: /forgot password\?/i }))
    await userEvent.type(screen.getByLabelText(/email address/i), 'client@stylestore.com')
    await userEvent.click(screen.getByRole('button', { name: /send reset link/i }))

    await waitFor(() => {
      expect(api).toHaveBeenCalledWith('/api/auth/forgot-password', {
        auth: false,
        method: 'POST',
        body: { email: 'client@stylestore.com' },
      })
      expect(screen.getByText(/password reset link has been dispatched/i)).toBeInTheDocument()
    })
  })
})
