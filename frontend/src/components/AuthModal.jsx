// src/components/AuthModal.jsx
import { useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { X, Mail, Lock, User, ArrowRight, CheckCircle2, AlertCircle } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../lib/api'

export default function AuthModal({ open, onClose }) {
  const { login, register } = useAuth()
  const [tab, setTab] = useState('login') // 'login' | 'register' | 'forgot'
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [successMessage, setSuccessMessage] = useState(null)

  if (!open) return null

  const handleSubmit = async e => {
    e.preventDefault()
    setError(null)
    setSuccessMessage(null)
    setLoading(true)

    try {
      if (tab === 'login') {
        await login(email, password)
        onClose()
      } else if (tab === 'register') {
        const regResult = await register(name, email, password)
        if (regResult?.pendingVerification) {
          setSuccessMessage(
            'Account created! Please check your email to verify your account before signing in.'
          )
          setTab('login')
          return
        }
        onClose()
      } else if (tab === 'forgot') {
        await api('/api/auth/forgot-password', {
          auth: false,
          method: 'POST',
          body: { email },
        })
        setSuccessMessage('Password reset link has been dispatched to your email.')
      }
    } catch (err) {
      setError(err.message || 'Authentication failed. Please check your credentials.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <AnimatePresence>
      <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
        {/* Backdrop */}
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          onClick={onClose}
          className="absolute inset-0 bg-black/80 backdrop-blur-md"
        />

        {/* Modal Box */}
        <motion.div
          role="dialog"
          aria-modal="true"
          initial={{ opacity: 0, scale: 0.95, y: 20 }}
          animate={{ opacity: 1, scale: 1, y: 0 }}
          exit={{ opacity: 0, scale: 0.95, y: 20 }}
          className="relative w-full max-w-md bg-[#0d0d11] border border-neutral-800 rounded-2xl shadow-2xl overflow-hidden z-10"
        >
          {/* Header */}
          <div className="p-6 border-b border-neutral-800/80 flex items-center justify-between">
            <div>
              <p className="text-[10px] tracking-[0.3em] uppercase text-neutral-400 font-mono">
                Private Client Portal
              </p>
              <h2 className="text-xl font-serif text-white tracking-wide mt-1">
                {tab === 'login' && 'Sign In to StyleStore'}
                {tab === 'register' && 'Create Your Account'}
                {tab === 'forgot' && 'Reset Account Password'}
              </h2>
            </div>
            <button
              onClick={onClose}
              className="p-2 text-neutral-400 hover:text-white rounded-lg hover:bg-neutral-800/60 transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Tab Selector */}
          {tab !== 'forgot' && (
            <div className="flex border-b border-neutral-800/80 bg-neutral-900/40">
              <button
                type="button"
                onClick={() => {
                  setTab('login')
                  setError(null)
                }}
                className={`flex-1 py-3 text-xs uppercase tracking-widest font-mono transition-colors ${
                  tab === 'login'
                    ? 'text-white border-b-2 border-white bg-neutral-800/30'
                    : 'text-neutral-400 hover:text-neutral-200'
                }`}
              >
                Sign In
              </button>
              <button
                type="button"
                onClick={() => {
                  setTab('register')
                  setError(null)
                }}
                className={`flex-1 py-3 text-xs uppercase tracking-widest font-mono transition-colors ${
                  tab === 'register'
                    ? 'text-white border-b-2 border-white bg-neutral-800/30'
                    : 'text-neutral-400 hover:text-neutral-200'
                }`}
              >
                Register
              </button>
            </div>
          )}

          {/* Form */}
          <form onSubmit={handleSubmit} className="p-6 space-y-4">
            {error && (
              <div className="p-3 bg-red-950/40 border border-red-800/50 rounded-xl flex items-center gap-2 text-xs text-red-300">
                <AlertCircle className="w-4 h-4 shrink-0 text-red-400" />
                <span>{error}</span>
              </div>
            )}

            {successMessage && (
              <div className="p-3 bg-emerald-950/40 border border-emerald-800/50 rounded-xl flex items-center gap-2 text-xs text-emerald-300">
                <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-400" />
                <span>{successMessage}</span>
              </div>
            )}

            {tab === 'register' && (
              <div className="space-y-1">
                <label
                  htmlFor="auth-name"
                  className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
                >
                  Full Name
                </label>
                <div className="relative">
                  <User className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-neutral-500" />
                  <input
                    id="auth-name"
                    type="text"
                    required
                    value={name}
                    onChange={e => setName(e.target.value)}
                    placeholder="Gokul N"
                    className="w-full pl-10 pr-4 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-500 transition-colors"
                  />
                </div>
              </div>
            )}

            <div className="space-y-1">
              <label
                htmlFor="auth-email"
                className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
              >
                Email Address
              </label>
              <div className="relative">
                <Mail className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-neutral-500" />
                <input
                  id="auth-email"
                  type="email"
                  required
                  value={email}
                  onChange={e => setEmail(e.target.value)}
                  placeholder="client@stylestore.com"
                  className="w-full pl-10 pr-4 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-500 transition-colors"
                />
              </div>
            </div>

            {tab !== 'forgot' && (
              <div className="space-y-1">
                <div className="flex items-center justify-between">
                  <label
                    htmlFor="auth-password"
                    className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
                  >
                    Password
                  </label>
                  {tab === 'login' && (
                    <button
                      type="button"
                      onClick={() => {
                        setTab('forgot')
                        setError(null)
                      }}
                      className="text-[11px] text-neutral-400 hover:text-white transition-colors"
                    >
                      Forgot password?
                    </button>
                  )}
                </div>
                <div className="relative">
                  <Lock className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-neutral-500" />
                  <input
                    id="auth-password"
                    type="password"
                    required
                    value={password}
                    onChange={e => setPassword(e.target.value)}
                    placeholder="••••••••"
                    className="w-full pl-10 pr-4 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-500 transition-colors"
                  />
                </div>
              </div>
            )}

            <button
              type="submit"
              disabled={loading}
              className="w-full mt-2 py-3 bg-white text-black font-medium text-xs uppercase tracking-widest font-mono rounded-xl hover:bg-neutral-200 transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
            >
              {loading ? (
                'Authenticating...'
              ) : (
                <>
                  {tab === 'login' && 'Sign In'}
                  {tab === 'register' && 'Create Account'}
                  {tab === 'forgot' && 'Send Reset Link'}
                  <ArrowRight className="w-4 h-4" />
                </>
              )}
            </button>

            {tab === 'forgot' && (
              <button
                type="button"
                onClick={() => {
                  setTab('login')
                  setError(null)
                }}
                className="w-full text-center text-xs text-neutral-400 hover:text-white font-mono uppercase tracking-wider transition-colors pt-2"
              >
                Back to Sign In
              </button>
            )}

            {/* Quick Demo Credentials hint */}
            <div className="pt-2 text-center text-[10px] text-neutral-500 font-mono">
              Demo: <span className="text-neutral-400">customer@stylestore.com</span> /{' '}
              <span className="text-neutral-400">Customer@123</span>
              <br />
              Admin: <span className="text-neutral-400">admin@stylestore.com</span> /{' '}
              <span className="text-neutral-400">Admin@123</span>
            </div>
          </form>
        </motion.div>
      </div>
    </AnimatePresence>
  )
}
