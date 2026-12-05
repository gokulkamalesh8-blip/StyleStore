// src/components/payment/PaymentModal.jsx
import React, { useState, useEffect } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import {
  X,
  CreditCard,
  Smartphone,
  Banknote,
  Building,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  ArrowRight,
  Lock,
} from 'lucide-react'
import { api } from '../../lib/api'

export default function PaymentModal({ open, order, onClose, onSignIn, onDone }) {
  const [method, setMethod] = useState('UPI') // 'UPI' | 'CARD' | 'NETBANKING' | 'COD'
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [config, setConfig] = useState(null)

  useEffect(() => {
    if (!open) return
    api('/api/payments/config', { auth: false })
      .then(setConfig)
      .catch(err => console.warn('Payment config error:', err))
  }, [open])

  if (!open || !order) return null

  const handlePay = async () => {
    setError(null)
    setLoading(true)

    try {
      if (method === 'COD') {
        // Cash on Delivery
        const res = await api('/api/payments/cod', {
          method: 'POST',
          body: { orderId: order.id },
        })
        onDone({
          status: 'COD_PENDING',
          orderId: order.id,
          method: 'COD',
          message: 'Order confirmed with Cash on Delivery.',
        })
        return
      }

      // Online Payment Initiation
      const initRes = await api('/api/payments/initiate', {
        method: 'POST',
        body: { orderId: order.id, method },
      })

      // Load Razorpay Script if not loaded
      if (typeof window.Razorpay === 'undefined') {
        await new Promise(resolve => {
          const script = document.createElement('script')
          script.src = 'https://checkout.razorpay.com/v1/checkout.js'
          script.onload = resolve
          script.onerror = resolve // fallback to test simulation
          document.body.appendChild(script)
        })
      }

      // If Razorpay SDK loaded and valid key provided, trigger official checkout
      if (window.Razorpay && initRes.keyId && initRes.keyId.startsWith('rzp_')) {
        const options = {
          key: initRes.keyId,
          amount: Math.round(Number(initRes.amount) * 100),
          currency: initRes.currency || 'INR',
          name: 'StyleStore Atelier',
          description: `Order #${order.id} Payment`,
          order_id: initRes.razorpayOrderId.startsWith('order_mock')
            ? undefined
            : initRes.razorpayOrderId,
          prefill: {
            name: initRes.customerName,
            email: initRes.customerEmail,
            contact: initRes.customerPhone,
          },
          theme: {
            color: '#08080a',
          },
          handler: async function (response) {
            try {
              const verifyRes = await api('/api/payments/verify', {
                method: 'POST',
                body: {
                  razorpayOrderId: initRes.razorpayOrderId,
                  razorpayPaymentId: response.razorpay_payment_id || `pay_${Date.now()}`,
                  razorpaySignature: response.razorpay_signature || 'mock_signature',
                },
              })
              onDone({
                status: verifyRes.status,
                orderId: order.id,
                method,
                message: verifyRes.message,
              })
            } catch (err) {
              setError(err.message || 'Payment verification failed.')
              setLoading(false)
            }
          },
          modal: {
            ondismiss: function () {
              setLoading(false)
            },
          },
        }

        const rzp = new window.Razorpay(options)
        rzp.open()
      } else {
        // Test Mode Simulation (for sandbox development without external API call)
        setTimeout(async () => {
          try {
            const mockPaymentId = `pay_mock_${Date.now()}`
            const mockSignature = `sig_mock_${order.id}`

            const verifyRes = await api('/api/payments/verify', {
              method: 'POST',
              body: {
                razorpayOrderId: initRes.razorpayOrderId,
                razorpayPaymentId: mockPaymentId,
                razorpaySignature: mockSignature,
              },
            })

            onDone({
              status: verifyRes.status,
              orderId: order.id,
              method,
              message: 'Test payment verified and confirmed on server.',
            })
          } catch (err) {
            setError(err.message || 'Verification error.')
            setLoading(false)
          }
        }, 1200)
      }
    } catch (err) {
      if (err.status === 401 && onSignIn) {
        onClose()
        onSignIn()
      } else {
        setError(err.message || 'Payment initiation failed.')
      }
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
          className="absolute inset-0 bg-black/85 backdrop-blur-md"
        />

        {/* Modal Box */}
        <motion.div
          initial={{ opacity: 0, scale: 0.95 }}
          animate={{ opacity: 1, scale: 1 }}
          exit={{ opacity: 0, scale: 0.95 }}
          className="relative w-full max-w-lg bg-[#0d0d12] border border-neutral-800 rounded-2xl shadow-2xl overflow-hidden z-10 space-y-5 p-6"
        >
          {/* Header */}
          <div className="flex items-center justify-between border-b border-neutral-800/80 pb-4">
            <div>
              <p className="text-[10px] font-mono tracking-[0.3em] uppercase text-neutral-400">
                Payment Verification Gateway
              </p>
              <h3 className="text-lg font-serif text-white tracking-wide mt-0.5">
                Complete Order #{order.id}
              </h3>
            </div>
            <button
              onClick={onClose}
              className="p-1.5 text-neutral-400 hover:text-white rounded-lg hover:bg-neutral-800 transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Amount Callout */}
          <div className="p-4 bg-neutral-900/80 border border-neutral-800 rounded-xl flex items-center justify-between">
            <span className="text-xs font-mono text-neutral-400 uppercase tracking-wider">
              Total Payable
            </span>
            <span className="text-xl font-mono text-white font-semibold">
              ₹{Number(order.total || order.totalAmount || 0).toLocaleString('en-IN')}
            </span>
          </div>

          {/* Error Message */}
          {error && (
            <div className="p-3 bg-red-950/40 border border-red-800/50 rounded-xl flex items-center gap-2 text-xs text-red-300">
              <AlertCircle className="w-4 h-4 shrink-0 text-red-400" />
              <span>{error}</span>
            </div>
          )}

          {/* Payment Methods */}
          <div className="space-y-2">
            <p className="text-[10px] font-mono uppercase tracking-widest text-neutral-500">
              Select Settlement Channel
            </p>

            {[
              {
                id: 'UPI',
                title: 'UPI / Google Pay / PhonePe',
                desc: 'Instant QR & Virtual Payment Address',
                icon: Smartphone,
              },
              {
                id: 'CARD',
                title: 'Credit / Debit Card',
                desc: 'Visa, Mastercard, RuPay, Amex',
                icon: CreditCard,
              },
              {
                id: 'NETBANKING',
                title: 'Net Banking',
                desc: 'All major Indian banking partners',
                icon: Building,
              },
              {
                id: 'COD',
                title: 'Cash on Delivery',
                desc: 'Pay cash upon delivery to your doorstep',
                icon: Banknote,
              },
            ].map(opt => {
              const Icon = opt.icon
              const selected = method === opt.id
              return (
                <div
                  key={opt.id}
                  onClick={() => setMethod(opt.id)}
                  className={`flex items-center gap-3.5 p-3.5 rounded-xl border cursor-pointer select-none transition-all ${
                    selected
                      ? 'bg-neutral-800/90 border-white text-white'
                      : 'bg-neutral-900/40 border-neutral-800/80 text-neutral-400 hover:border-neutral-700 hover:text-neutral-200'
                  }`}
                >
                  <div
                    className={`p-2 rounded-lg border ${
                      selected
                        ? 'bg-white text-black border-white'
                        : 'bg-neutral-800 border-neutral-700 text-neutral-400'
                    }`}
                  >
                    <Icon className="w-4 h-4" />
                  </div>
                  <div className="flex-1">
                    <p className="text-xs font-serif text-white font-medium">{opt.title}</p>
                    <p className="text-[11px] font-mono text-neutral-500">{opt.desc}</p>
                  </div>
                  <div
                    className={`w-4 h-4 rounded-full border-2 flex items-center justify-center ${
                      selected ? 'border-white' : 'border-neutral-700'
                    }`}
                  >
                    {selected && <div className="w-2 h-2 rounded-full bg-white" />}
                  </div>
                </div>
              )
            })}
          </div>

          {/* Security Assurance */}
          <div className="flex items-center gap-2 text-[11px] text-neutral-500 font-mono pt-1">
            <Lock className="w-3.5 h-3.5 text-neutral-400" />
            <span>256-Bit Encrypted · Verified with Razorpay Signature Check</span>
          </div>

          {/* Action Buttons */}
          <div className="space-y-2 pt-2">
            <button
              onClick={handlePay}
              disabled={loading}
              className="w-full py-3.5 bg-white text-black font-mono text-xs uppercase tracking-widest font-semibold rounded-xl hover:bg-neutral-200 transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
            >
              {loading ? (
                'Securing Transaction...'
              ) : (
                <>
                  {method === 'COD' ? 'Confirm Cash on Delivery' : 'Proceed with Razorpay'}
                  <ArrowRight className="w-4 h-4" />
                </>
              )}
            </button>

            <button
              type="button"
              onClick={onClose}
              className="w-full text-center py-2 text-xs font-mono uppercase text-neutral-500 hover:text-neutral-300 transition-colors"
            >
              Pay Later (Order preserved in My Orders)
            </button>
          </div>
        </motion.div>
      </div>
    </AnimatePresence>
  )
}
