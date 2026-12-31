// src/components/OrderTrackingModal.jsx
import { useState, useEffect, useCallback } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { X, Search, Package, Truck, MapPin, Copy, Check, AlertCircle } from 'lucide-react'
import { api } from '../lib/api'
import { useAuth } from '../context/AuthContext'
import { getGuestOrderToken } from '../lib/guestOrderToken'

export default function OrderTrackingModal({ open, onClose, initialOrderId }) {
  const { user } = useAuth()
  const isAuthenticated = Boolean(user)
  const [searchQuery, setSearchQuery] = useState(initialOrderId ? String(initialOrderId) : '')
  const [trackingData, setTrackingData] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [copied, setCopied] = useState(false)

  const loadTracking = useCallback(
    async queryToSearch => {
      const q = (queryToSearch || searchQuery || '').trim()
      if (!q) {
        setError('Please provide an Order ID or Tracking Number.')
        return
      }

      if (!isAuthenticated) {
        const numericMatch = q.match(/^#?(\d+)$/)
        const orderId = numericMatch ? numericMatch[1] : null
        const token = orderId ? getGuestOrderToken(orderId) : null
        if (!token) {
          setError(
            'Guest tracking requires the original checkout session token, or sign in to view your order.'
          )
          setTrackingData(null)
          return
        }

        setLoading(true)
        setError(null)
        try {
          const data = await api(`/api/orders/track?query=${encodeURIComponent(q)}`, {
            auth: false,
            headers: { 'X-Guest-Token': token },
          })
          setTrackingData(data)
        } catch (err) {
          if (err?.status === 401 || err?.status === 403) {
            setError(
              'Guest tracking requires the original checkout session token, or sign in to view your order.'
            )
          } else {
            setError(err.message || 'No tracking status found for this order.')
          }
          setTrackingData(null)
        } finally {
          setLoading(false)
        }
        return
      }

      setLoading(true)
      setError(null)

      try {
        const data = await api(`/api/orders/track?query=${encodeURIComponent(q)}`)
        setTrackingData(data)
      } catch (err) {
        if (err?.status === 401 || err?.status === 403) {
          setError('Unable to verify access for this order. Please sign in again.')
        } else {
          setError(err.message || 'No tracking status found for this order.')
        }
        setTrackingData(null)
      } finally {
        setLoading(false)
      }
    },
    [searchQuery, isAuthenticated]
  )

  useEffect(() => {
    let active = true
    Promise.resolve().then(() => {
      if (!active) return
      if (!open) {
        setTrackingData(null)
        setError(null)
        return
      }
      if (initialOrderId) {
        setSearchQuery(String(initialOrderId))
        loadTracking(String(initialOrderId))
      }
    })
    return () => {
      active = false
    }
  }, [open, initialOrderId, loadTracking])

  const handleCopyTracking = () => {
    if (!trackingData?.trackingNumber) return
    navigator.clipboard.writeText(trackingData.trackingNumber)
    setCopied(true)
    setTimeout(() => setCopied(false), 2000)
  }

  if (!open) return null

  return (
    <AnimatePresence>
      <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-6">
        {/* Backdrop */}
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          onClick={onClose}
          className="absolute inset-0 bg-black/85 backdrop-blur-md"
        />

        {/* Modal Window */}
        <motion.div
          initial={{ opacity: 0, scale: 0.95 }}
          animate={{ opacity: 1, scale: 1 }}
          exit={{ opacity: 0, scale: 0.95 }}
          className="relative w-full max-w-3xl max-h-[92vh] bg-[#0c0c10] border border-neutral-800 rounded-3xl shadow-2xl overflow-hidden z-10 flex flex-col text-neutral-100"
        >
          {/* Header */}
          <div className="p-5 sm:p-6 border-b border-neutral-800/80 flex items-center justify-between shrink-0 bg-[#0e0e13]">
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-2xl bg-neutral-900 border border-neutral-800 flex items-center justify-center">
                <Truck className="w-5 h-5 text-white" />
              </div>
              <div>
                <p className="text-[10px] font-mono tracking-[0.3em] uppercase text-neutral-400">
                  Concierge Courier Service
                </p>
                <h2 className="text-lg sm:text-xl font-serif text-white tracking-wide mt-0.5">
                  Shipment Tracking Portal
                </h2>
              </div>
            </div>

            <button
              onClick={onClose}
              className="p-2 text-neutral-400 hover:text-white rounded-xl hover:bg-neutral-800 transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Quick Search Bar */}
          <div className="p-4 sm:p-5 border-b border-neutral-900 bg-neutral-950/60 shrink-0">
            <form
              onSubmit={e => {
                e.preventDefault()
                loadTracking()
              }}
              className="flex gap-2"
            >
              <div className="relative flex-1">
                <Search className="w-4 h-4 text-neutral-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={e => setSearchQuery(e.target.value)}
                  placeholder="Enter Order ID (e.g. 1001) or Tracking # (e.g. STY-EXP-847291)..."
                  className="w-full pl-10 pr-4 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-xs sm:text-sm text-white placeholder-neutral-500 focus:outline-none focus:border-neutral-600 transition-colors"
                />
              </div>
              <button
                type="submit"
                disabled={loading}
                className="px-5 py-2.5 bg-white text-black font-mono text-xs uppercase tracking-wider font-semibold rounded-xl hover:bg-neutral-200 transition-colors disabled:opacity-50"
              >
                {loading ? 'Locating...' : 'Track'}
              </button>
            </form>

            {error && (
              <div className="mt-3 p-3 bg-red-950/40 border border-red-800/50 rounded-xl flex items-center gap-2 text-xs text-red-300">
                <AlertCircle className="w-4 h-4 shrink-0 text-red-400" />
                <span>{error}</span>
              </div>
            )}
          </div>

          {/* Scrollable Tracking Content */}
          <div className="flex-1 overflow-y-auto p-5 sm:p-7 space-y-6">
            {!trackingData && !loading && !error && (
              <div className="text-center py-16 space-y-3">
                <Package className="w-10 h-10 text-neutral-600 mx-auto" />
                <p className="font-serif text-base text-neutral-300">
                  Track Where Your Creation Is
                </p>
                <p className="text-xs text-neutral-500 font-mono max-w-sm mx-auto">
                  Follow every movement of your tailored garments from atelier inspection to your
                  doorstep.
                </p>
              </div>
            )}

            {trackingData && (
              <div className="space-y-6">
                {/* Status Hero Card */}
                <div className="p-5 bg-neutral-900/70 border border-neutral-800 rounded-2xl flex flex-wrap items-center justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs text-neutral-400">
                        ORDER #{trackingData.orderId}
                      </span>
                      <span className="text-neutral-600">·</span>
                      <button
                        onClick={handleCopyTracking}
                        className="flex items-center gap-1.5 text-xs font-mono text-white hover:text-neutral-300 group"
                      >
                        <span>{trackingData.trackingNumber}</span>
                        {copied ? (
                          <Check className="w-3.5 h-3.5 text-emerald-400" />
                        ) : (
                          <Copy className="w-3.5 h-3.5 text-neutral-500 group-hover:text-white" />
                        )}
                      </button>
                    </div>
                    <p className="text-sm sm:text-base font-serif text-white font-medium">
                      Courier:{' '}
                      <span className="text-neutral-300">{trackingData.courierPartner}</span>
                    </p>
                    <p className="text-xs font-mono text-neutral-400 flex items-center gap-1.5 pt-0.5">
                      <MapPin className="w-3.5 h-3.5 text-neutral-500 shrink-0" />
                      <span>{trackingData.currentLocation}</span>
                    </p>
                  </div>

                  <div className="text-right">
                    <span
                      className={`inline-block text-[11px] font-mono uppercase tracking-wider px-3 py-1 rounded-full border mb-1.5 ${
                        trackingData.currentStatus === 'DELIVERED'
                          ? 'bg-emerald-950/50 border-emerald-700 text-emerald-400'
                          : trackingData.currentStatus === 'SHIPPED' ||
                              trackingData.currentStatus === 'OUT_FOR_DELIVERY'
                            ? 'bg-blue-950/50 border-blue-700 text-blue-400'
                            : 'bg-amber-950/50 border-amber-700 text-amber-400'
                      }`}
                    >
                      {trackingData.currentStatus.replace(/_/g, ' ')}
                    </span>
                    <p className="text-[11px] font-mono text-neutral-400">
                      {trackingData.estimatedDelivery}
                    </p>
                  </div>
                </div>

                {/* 6-Milestone Interactive Timeline */}
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-xs font-mono uppercase tracking-[0.2em] text-neutral-400">
                      Step-by-Step Delivery Progress
                    </h3>
                    <span className="text-[11px] font-mono text-neutral-500">
                      Stage {trackingData.milestones.filter(m => m.state === 'COMPLETED').length} of
                      6
                    </span>
                  </div>

                  <div className="p-5 sm:p-6 bg-neutral-950/80 border border-neutral-900 rounded-2xl relative">
                    <div className="space-y-7 relative">
                      {trackingData.milestones.map((m, idx) => {
                        const isCompleted = m.state === 'COMPLETED'
                        const isInProgress = m.state === 'IN_PROGRESS'
                        const isLast = idx === trackingData.milestones.length - 1

                        return (
                          <div key={m.step} className="relative flex items-start gap-4">
                            {/* Vertical connector line */}
                            {!isLast && (
                              <div
                                className={`absolute left-3.5 top-7 w-[2px] h-[calc(100%+8px)] transition-colors ${
                                  isCompleted
                                    ? 'bg-white'
                                    : isInProgress
                                      ? 'bg-gradient-to-b from-white to-neutral-800'
                                      : 'bg-neutral-800'
                                }`}
                              />
                            )}

                            {/* Node icon */}
                            <div className="relative z-10 shrink-0">
                              {isCompleted ? (
                                <div className="w-7 h-7 rounded-full bg-white text-black flex items-center justify-center shadow-[0_0_15px_rgba(255,255,255,0.4)]">
                                  <Check className="w-4 h-4 stroke-[3]" />
                                </div>
                              ) : isInProgress ? (
                                <div className="w-7 h-7 rounded-full bg-blue-500/20 border-2 border-blue-400 flex items-center justify-center animate-pulse">
                                  <div className="w-2.5 h-2.5 rounded-full bg-blue-400 shadow-[0_0_10px_#60a5fa]" />
                                </div>
                              ) : (
                                <div className="w-7 h-7 rounded-full bg-neutral-900 border border-neutral-700 flex items-center justify-center text-[10px] font-mono text-neutral-500">
                                  {m.step}
                                </div>
                              )}
                            </div>

                            {/* Node content */}
                            <div className="flex-1 min-w-0">
                              <div className="flex flex-wrap items-center justify-between gap-2">
                                <div className="flex items-center gap-2">
                                  <h4
                                    className={`text-sm font-serif ${
                                      isCompleted
                                        ? 'text-white font-medium'
                                        : isInProgress
                                          ? 'text-blue-300 font-semibold'
                                          : 'text-neutral-500'
                                    }`}
                                  >
                                    {m.title}
                                  </h4>
                                  <span
                                    className={`text-[9px] font-mono uppercase tracking-wider px-2 py-0.5 rounded ${
                                      isCompleted
                                        ? 'bg-neutral-800 text-neutral-300'
                                        : isInProgress
                                          ? 'bg-blue-950 border border-blue-800 text-blue-300'
                                          : 'text-neutral-600'
                                    }`}
                                  >
                                    {isCompleted
                                      ? 'Completed'
                                      : isInProgress
                                        ? 'In Progress'
                                        : 'Pending'}
                                  </span>
                                </div>

                                <span className="text-[11px] font-mono text-neutral-400">
                                  {m.timestamp}
                                </span>
                              </div>

                              <p className="text-xs text-neutral-400 mt-1 font-mono leading-relaxed">
                                {m.description}
                              </p>

                              {m.details && (
                                <p className="text-[11px] text-neutral-500 mt-0.5 font-mono italic">
                                  {m.details}
                                </p>
                              )}
                            </div>
                          </div>
                        )
                      })}
                    </div>
                  </div>
                </div>

                {/* Recipient Address & Packaged Creations */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  {/* Address */}
                  <div className="p-4 bg-neutral-900/50 border border-neutral-800/80 rounded-xl space-y-1.5">
                    <p className="text-[10px] font-mono uppercase tracking-widest text-neutral-400 flex items-center gap-1.5">
                      <MapPin className="w-3.5 h-3.5 text-neutral-500" />
                      Delivery Destination
                    </p>
                    <p className="font-serif text-sm text-white">{trackingData.recipientName}</p>
                    <p className="text-xs text-neutral-400 font-mono leading-relaxed">
                      {trackingData.deliveryAddress}
                    </p>
                    <p className="text-xs text-neutral-500 font-mono">
                      Contact: {trackingData.recipientPhone}
                    </p>
                  </div>

                  {/* Shipment Contents */}
                  <div className="p-4 bg-neutral-900/50 border border-neutral-800/80 rounded-xl space-y-2">
                    <p className="text-[10px] font-mono uppercase tracking-widest text-neutral-400 flex items-center gap-1.5">
                      <Package className="w-3.5 h-3.5 text-neutral-500" />
                      Shipment Enclosure ({trackingData.items?.length || 0} Pieces)
                    </p>
                    <div className="max-h-24 overflow-y-auto space-y-2 pr-1">
                      {trackingData.items?.map((item, i) => (
                        <div
                          key={i}
                          className="flex items-center justify-between text-xs font-mono"
                        >
                          <span className="truncate text-neutral-300 font-serif pr-2">
                            {item.productName} ({item.size} · {item.color})
                          </span>
                          <span className="text-neutral-400 shrink-0">×{item.quantity}</span>
                        </div>
                      ))}
                    </div>
                  </div>
                </div>
              </div>
            )}
          </div>
        </motion.div>
      </div>
    </AnimatePresence>
  )
}
