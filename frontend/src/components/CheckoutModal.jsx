// src/components/CheckoutModal.jsx
import { useState, useEffect, useRef } from 'react'
import {
  X,
  Truck,
  ArrowRight,
  AlertCircle,
  MapPin,
  Tag,
  CheckCircle2,
  UserCheck,
} from 'lucide-react'
import { api } from '../lib/api'
import { saveGuestOrderToken } from '../lib/guestOrderToken'
import { useAuth } from '../context/AuthContext'
import { useCart } from '../context/CartContext'
import { useModalFocusTrap } from '../lib/useModalFocusTrap'

export default function CheckoutModal({
  isOpen,
  onClose,
  items: customItems,
  onOrderSuccess,
  onInitiatePayment,
}) {
  const { user } = useAuth()
  const { items: cartItems } = useCart()
  const items = customItems || cartItems
  const dialogRef = useRef(null)
  useModalFocusTrap(isOpen, dialogRef, onClose)

  const [customerName, setCustomerName] = useState(user?.name || '')
  const [phoneNumber, setPhoneNumber] = useState(user?.phone || '')
  const [guestEmail, setGuestEmail] = useState('')
  const [pinCode, setPinCode] = useState('')
  const [deliveryEstimate, setDeliveryEstimate] = useState(null)
  const [pinError, setPinError] = useState('')
  const [deliveryAddress, setDeliveryAddress] = useState('')
  const [couponInput, setCouponInput] = useState('')
  const [appliedCoupon, setAppliedCoupon] = useState(null)
  const [couponError, setCouponError] = useState('')
  const [loading, setLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [addresses, setAddresses] = useState([])

  useEffect(() => {
    if (!isOpen) return
    let active = true
    Promise.resolve().then(() => {
      if (!active) return
      setCouponError('')
      setPinError('')
      if (user) {
        setCustomerName(user.name || '')
        setPhoneNumber(user.phone || '')
        api('/api/me/addresses')
          .then(addrs => {
            if (!active) return
            setAddresses(addrs || [])
            const def = addrs?.find(a => a.isDefault) || addrs?.[0]
            if (def) {
              setCustomerName(def.fullName || user.name)
              setPhoneNumber(def.phone || user.phone)
              setPinCode(def.postalCode || '')
              setDeliveryAddress(
                `${def.streetAddress}, ${def.city}, ${def.state} - ${def.postalCode}`
              )
            }
          })
          .catch(() => {})
      }
    })
    return () => {
      active = false
    }
  }, [isOpen, user])

  if (!isOpen) return null

  const subtotal = items.reduce(
    (sum, item) => sum + Number(item.unitPrice || item.price || 0) * (item.quantity || 1),
    0
  )
  const discountAmount = appliedCoupon ? Number(appliedCoupon.discountAmount || 0) : 0
  const discountedSubtotal = Math.max(0, subtotal - discountAmount)
  const shippingFee = discountedSubtotal >= 1499 ? 0 : 99
  const grandTotal = discountedSubtotal + shippingFee

  const handleApplyCoupon = async () => {
    setCouponError('')
    if (!couponInput.trim()) {
      setCouponError('Enter a coupon code (e.g. ATELIER10, WELCOME500).')
      return
    }
    try {
      const res = await api('/api/coupons/validate', {
        auth: false,
        method: 'POST',
        body: { code: couponInput.trim(), subtotal },
      })
      setAppliedCoupon(res)
    } catch (err) {
      setAppliedCoupon(null)
      setCouponError(err.message || 'Invalid coupon code.')
    }
  }

  const handleCheckPin = async () => {
    setPinError('')
    setDeliveryEstimate(null)
    if (!/^[1-9][0-9]{5}$/.test(pinCode.trim())) {
      setPinError('Enter a valid 6-digit Indian PIN code.')
      return
    }
    try {
      const res = await api(
        `/api/delivery/estimate?pinCode=${encodeURIComponent(pinCode.trim())}`,
        {
          auth: false,
        }
      )
      setDeliveryEstimate(res)
    } catch (err) {
      setPinError(err.message || 'Could not verify PIN code.')
    }
  }

  const handleSubmit = async e => {
    e.preventDefault()
    setErrorMessage('')

    if (!customerName.trim() || !phoneNumber.trim() || !deliveryAddress.trim()) {
      setErrorMessage(
        'Please fill in your recipient name, 10-digit phone number, and delivery address.'
      )
      return
    }
    if (!user && guestEmail && !guestEmail.includes('@')) {
      setErrorMessage('Please enter a valid email address for guest order confirmation.')
      return
    }
    if (items.length === 0) {
      setErrorMessage('Your bag has no items.')
      return
    }

    setLoading(true)

    try {
      const payload = {
        customerName: customerName.trim(),
        phoneNumber: phoneNumber.trim(),
        deliveryAddress: pinCode.trim()
          ? `${deliveryAddress.trim()} (PIN: ${pinCode.trim()})`
          : deliveryAddress.trim(),
        couponCode: appliedCoupon?.code || null,
        guestEmail: !user && guestEmail.trim() ? guestEmail.trim() : null,
        items: items.map(i => ({
          productId: i.productId || i.id,
          size: i.size || i.selectedSize || 'M',
          color: i.colour || i.color || i.selectedColor || 'Default',
          quantity: i.quantity || 1,
        })),
      }

      const payloadSignature = JSON.stringify(payload)
      let idempotencyKey = null
      try {
        const stored = JSON.parse(
          sessionStorage.getItem('stylestore_checkout_idempotency') || 'null'
        )
        if (stored?.key && stored?.signature === payloadSignature) {
          idempotencyKey = stored.key
        } else {
          idempotencyKey =
            typeof crypto !== 'undefined' && crypto.randomUUID
              ? crypto.randomUUID()
              : `chk-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
          sessionStorage.setItem(
            'stylestore_checkout_idempotency',
            JSON.stringify({ key: idempotencyKey, signature: payloadSignature })
          )
        }
      } catch {
        idempotencyKey = `chk-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
      }

      const orderData = await api('/api/orders/checkout', {
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey },
        body: payload,
      })

      try {
        sessionStorage.removeItem('stylestore_checkout_idempotency')
      } catch {
        // Ignore storage errors
      }

      saveGuestOrderToken(orderData.id || orderData.orderId, orderData.guestAccessToken)

      onClose()

      if (onInitiatePayment) {
        onInitiatePayment({
          id: orderData.id || orderData.orderId,
          total: orderData.totalAmount || grandTotal,
          customerName: orderData.customerName || customerName,
        })
      } else {
        onOrderSuccess(orderData)
      }
    } catch (err) {
      if (err?.status === 409) {
        setErrorMessage(
          'This checkout request is already being processed or conflicts with a previous attempt. Please refresh or start a new order.'
        )
      } else {
        setErrorMessage(err.message || 'Unable to place order at this moment.')
      }
    } finally {
      setLoading(false)
    }
  }

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Checkout Delivery Details"
      className="fixed inset-0 z-50 overflow-y-auto bg-black/85 backdrop-blur-md flex items-center justify-center p-3 sm:p-6 animate-in fade-in duration-200"
    >
      <div
        ref={dialogRef}
        className="bg-[#0b0b0e] rounded-3xl max-w-2xl w-full shadow-2xl relative border border-neutral-800 overflow-hidden my-auto max-h-[95vh] flex flex-col text-neutral-100"
      >
        {/* Header */}
        <div className="p-5 border-b border-neutral-900 flex items-center justify-between bg-[#070709]">
          <div>
            <span className="text-[10px] font-mono uppercase tracking-widest text-neutral-400">
              Stage 01 of 02 · Checkout
            </span>
            <h2 className="font-serif text-xl font-bold text-white tracking-wide">
              Atelier Delivery Details
            </h2>
          </div>
          <button
            type="button"
            aria-label="Close checkout"
            onClick={onClose}
            className="p-1.5 rounded-full text-neutral-400 hover:text-white hover:bg-neutral-900 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-6 overflow-y-auto space-y-5">
          {!user && (
            <div className="p-3.5 bg-neutral-900/70 border border-neutral-800 rounded-xl flex items-start gap-2.5 text-xs text-neutral-300">
              <UserCheck className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" aria-hidden="true" />
              <div className="space-y-1 flex-1">
                <p className="font-semibold text-white">Continuing as Guest</p>
                <p className="text-[11px] text-neutral-400">
                  No account needed. Enter an email below to receive your GST invoice and order
                  tracking link.
                </p>
              </div>
            </div>
          )}

          {errorMessage && (
            <div className="p-3 bg-red-950/40 border border-red-800/50 rounded-xl flex items-center gap-2 text-xs text-red-300">
              <AlertCircle className="w-4 h-4 shrink-0 text-red-400" />
              <span>{errorMessage}</span>
            </div>
          )}

          {/* Saved Addresses Pill Selector */}
          {addresses.length > 0 && (
            <div className="space-y-2">
              <span className="text-[10px] font-mono uppercase tracking-widest text-neutral-400 flex items-center gap-1.5">
                <MapPin className="w-3.5 h-3.5" />
                Select Saved Destination:
              </span>
              <div className="flex flex-wrap gap-2">
                {addresses.map(a => (
                  <button
                    type="button"
                    key={a.id}
                    onClick={() => {
                      setCustomerName(a.fullName)
                      setPhoneNumber(a.phone)
                      setPinCode(a.postalCode || '')
                      setDeliveryAddress(
                        `${a.streetAddress}, ${a.city}, ${a.state} - ${a.postalCode}`
                      )
                    }}
                    className="px-3 py-1.5 bg-neutral-900 hover:bg-neutral-800 border border-neutral-800 hover:border-neutral-700 rounded-lg text-xs font-mono text-neutral-300 text-left transition-colors"
                  >
                    <strong>{a.city}</strong> ({a.fullName})
                  </button>
                ))}
              </div>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="space-y-1">
              <label
                htmlFor="checkout-name"
                className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
              >
                Recipient Full Name
              </label>
              <input
                id="checkout-name"
                type="text"
                required
                value={customerName}
                onChange={e => setCustomerName(e.target.value)}
                placeholder="Gokul N"
                className="w-full px-3.5 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white focus:outline-none focus:border-neutral-500"
              />
            </div>

            <div className="space-y-1">
              <label
                htmlFor="checkout-phone"
                className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
              >
                10-Digit Mobile Number
              </label>
              <input
                id="checkout-phone"
                type="tel"
                required
                maxLength={10}
                value={phoneNumber}
                onChange={e => setPhoneNumber(e.target.value.replace(/\D/g, ''))}
                placeholder="9876543210"
                className="w-full px-3.5 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white focus:outline-none focus:border-neutral-500"
              />
            </div>
          </div>

          {!user && (
            <div className="space-y-1">
              <label
                htmlFor="checkout-guest-email"
                className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
              >
                Guest Email (for GST Invoice &amp; Order Updates)
              </label>
              <input
                id="checkout-guest-email"
                type="email"
                value={guestEmail}
                onChange={e => setGuestEmail(e.target.value)}
                placeholder="guest@example.com"
                className="w-full px-3.5 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white focus:outline-none focus:border-neutral-500"
              />
            </div>
          )}

          {/* PIN Code Validation & Delivery Estimate */}
          <div className="space-y-1.5">
            <label
              htmlFor="checkout-pin"
              className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
            >
              PIN Code &amp; Delivery Estimate
            </label>
            <div className="flex gap-2">
              <input
                id="checkout-pin"
                type="text"
                maxLength={6}
                value={pinCode}
                onChange={e => setPinCode(e.target.value.replace(/\D/g, ''))}
                placeholder="400001"
                className="w-40 px-3.5 py-2 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white font-mono focus:outline-none focus:border-neutral-500"
              />
              <button
                type="button"
                onClick={handleCheckPin}
                className="px-4 py-2 rounded-xl border border-neutral-700 bg-neutral-900 hover:bg-neutral-800 text-xs font-mono text-white transition-colors"
              >
                Check PIN
              </button>
            </div>
            {pinError && <p className="text-[11px] font-mono text-red-400">{pinError}</p>}
            {deliveryEstimate && (
              <p className="text-[11px] font-mono text-emerald-400 flex items-center gap-1.5">
                <Truck className="w-3.5 h-3.5" />
                {deliveryEstimate.zone}: {deliveryEstimate.estimatedWindow} via{' '}
                {deliveryEstimate.courierPartner}
              </p>
            )}
          </div>

          <div className="space-y-1">
            <label
              htmlFor="checkout-address"
              className="text-xs text-neutral-400 font-mono uppercase tracking-wider"
            >
              Complete Delivery Address
            </label>
            <textarea
              id="checkout-address"
              required
              rows={2}
              value={deliveryAddress}
              onChange={e => setDeliveryAddress(e.target.value)}
              placeholder="Apartment / Suite, Building, Street, City, State, PIN Code"
              className="w-full px-3.5 py-2.5 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white focus:outline-none focus:border-neutral-500"
            />
          </div>

          {/* Coupon Code Input */}
          <div className="space-y-1.5 pt-2 border-t border-neutral-900">
            <label
              htmlFor="checkout-coupon"
              className="text-xs text-neutral-400 font-mono uppercase tracking-wider flex items-center gap-1.5"
            >
              <Tag className="w-3.5 h-3.5" /> Promotional Coupon Code
            </label>
            <div className="flex gap-2">
              <input
                id="checkout-coupon"
                type="text"
                value={couponInput}
                onChange={e => setCouponInput(e.target.value.toUpperCase())}
                placeholder="ATELIER10 / WELCOME500"
                className="flex-1 px-3.5 py-2 bg-neutral-900 border border-neutral-800 rounded-xl text-sm text-white font-mono uppercase focus:outline-none focus:border-neutral-500"
              />
              <button
                type="button"
                onClick={handleApplyCoupon}
                className="px-4 py-2 rounded-xl bg-neutral-800 hover:bg-neutral-700 text-xs font-mono uppercase tracking-wider text-white transition-colors"
              >
                Apply
              </button>
              {appliedCoupon && (
                <button
                  type="button"
                  onClick={() => {
                    setAppliedCoupon(null)
                    setCouponInput('')
                  }}
                  className="px-3 py-2 rounded-xl border border-neutral-800 text-xs font-mono text-neutral-400 hover:text-white"
                >
                  Remove
                </button>
              )}
            </div>
            {couponError && <p className="text-[11px] font-mono text-red-400">{couponError}</p>}
            {appliedCoupon && (
              <p className="text-[11px] font-mono text-emerald-400 flex items-center gap-1.5">
                <CheckCircle2 className="w-3.5 h-3.5" /> {appliedCoupon.message}
              </p>
            )}
          </div>

          {/* Total Calculation */}
          <div className="p-4 bg-neutral-900/80 border border-neutral-800 rounded-2xl space-y-1.5 font-mono text-xs">
            <div className="flex justify-between text-neutral-400">
              <span>Subtotal</span>
              <span>₹{subtotal.toLocaleString('en-IN')}</span>
            </div>
            {discountAmount > 0 && (
              <div className="flex justify-between text-emerald-400">
                <span>Coupon ({appliedCoupon.code})</span>
                <span>-₹{discountAmount.toLocaleString('en-IN')}</span>
              </div>
            )}
            <div className="flex justify-between text-neutral-400">
              <span>Express Courier</span>
              <span>{shippingFee === 0 ? 'Complimentary' : `₹${shippingFee}`}</span>
            </div>
            <div className="flex justify-between text-white font-bold text-sm pt-2 border-t border-neutral-800">
              <span>Grand Total</span>
              <span>₹{grandTotal.toLocaleString('en-IN')}</span>
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-3.5 bg-white text-black font-mono text-xs uppercase tracking-widest font-bold rounded-xl hover:bg-neutral-200 transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
          >
            {loading ? (
              'Creating Order...'
            ) : (
              <>
                Proceed to Payment Step
                <ArrowRight className="w-4 h-4" />
              </>
            )}
          </button>
        </form>
      </div>
    </div>
  )
}
