// src/components/dashboard/CustomerDashboard.jsx
import { useState, useEffect, useCallback } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import {
  X,
  Package,
  Heart,
  RotateCcw,
  Star,
  MapPin,
  Shield,
  CheckCircle,
  Truck,
  Plus,
  ChevronDown,
  ChevronUp,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { useWishlist } from '../../context/WishlistContext'
import { useCart } from '../../context/CartContext'
import { api, API_BASE } from '../../lib/api'
import { downloadOrderInvoice } from '../../lib/guestOrderToken'

export default function CustomerDashboard({
  open,
  onClose,
  onOpenProduct,
  onPayNow,
  onTrackOrder,
}) {
  const { user, logout } = useAuth()
  const { toggle: toggleWishlist } = useWishlist()
  const { add: addToCart } = useCart()

  const [activeTab, setActiveTab] = useState('orders') // 'orders'|'wishlist'|'returns'|'reviews'|'addresses'|'profile'

  // Data states
  const [orders, setOrders] = useState([])
  const [wishlistItems, setWishlistItems] = useState([])
  const [returns, setReturns] = useState([])
  const [reviews, setReviews] = useState([])
  const [pendingReviews, setPendingReviews] = useState([])
  const [addresses, setAddresses] = useState([])
  const [loading, setLoading] = useState(false)
  const [expandedOrderId, setExpandedOrderId] = useState(null)

  // Return & Exchange modal state
  const [returnModal, setReturnModal] = useState({
    open: false,
    order: null,
    item: null,
    requestType: 'RETURN', // 'RETURN' or 'EXCHANGE'
    reasonCategory: 'WRONG_SIZE',
    reason: '',
    quantity: 1,
    exchangeSize: 'L',
    exchangeColor: '',
    photoUrl: '',
  })
  // Review modal state
  const [reviewModal, setReviewModal] = useState({
    open: false,
    productId: null,
    productName: '',
    rating: 5,
    title: '',
    comment: '',
    photoUrl: '',
  })
  // Address modal state
  const [addressModal, setAddressModal] = useState({
    open: false,
    id: null,
    fullName: '',
    phone: '',
    streetAddress: '',
    city: '',
    state: '',
    postalCode: '',
    isDefault: false,
  })
  // Profile state
  const [profileName, setProfileName] = useState(user?.name || '')
  const [profilePhone, setProfilePhone] = useState(user?.phone || '')
  const [profileMsg, setProfileMsg] = useState(null)
  // Password state
  const [oldPassword, setOldPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [pwMsg, setPwMsg] = useState(null)

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      if (activeTab === 'orders') {
        const data = await api('/api/me/orders')
        setOrders(data || [])
      } else if (activeTab === 'wishlist') {
        const data = await api('/api/me/wishlist')
        setWishlistItems(data || [])
      } else if (activeTab === 'returns') {
        const data = await api('/api/me/returns')
        setReturns(data || [])
      } else if (activeTab === 'reviews') {
        const myRevs = await api('/api/me/reviews')
        const pending = await api('/api/me/reviews/pending')
        setReviews(myRevs || [])
        setPendingReviews(pending || [])
      } else if (activeTab === 'addresses') {
        const data = await api('/api/me/addresses')
        setAddresses(data || [])
      } else if (activeTab === 'profile') {
        const p = await api('/api/me/profile')
        setProfileName(p.name || '')
      }
    } catch (err) {
      console.warn('Dashboard fetch error:', err)
    } finally {
      setLoading(false)
    }
  }, [activeTab])

  useEffect(() => {
    if (!open || !user) return
    let active = true
    Promise.resolve().then(() => {
      if (active) loadData()
    })
    return () => {
      active = false
    }
  }, [open, user, loadData])

  if (!open || !user) return null

  // Handle return / exchange submission
  const handleSubmitReturn = async e => {
    e.preventDefault()
    try {
      await api('/api/me/returns', {
        method: 'POST',
        body: {
          orderId: returnModal.order.id,
          orderItemId: returnModal.item.id,
          requestType: returnModal.requestType,
          quantity: Number(returnModal.quantity),
          reasonCategory: returnModal.reasonCategory,
          reason: returnModal.reason,
          exchangeSize: returnModal.requestType === 'EXCHANGE' ? returnModal.exchangeSize : null,
          exchangeColor: returnModal.requestType === 'EXCHANGE' ? returnModal.exchangeColor : null,
          photoUrl: returnModal.photoUrl || null,
        },
      })
      setReturnModal({
        open: false,
        order: null,
        item: null,
        requestType: 'RETURN',
        reasonCategory: 'WRONG_SIZE',
        reason: '',
        quantity: 1,
        exchangeSize: 'L',
        exchangeColor: '',
        photoUrl: '',
      })
      loadData()
    } catch (err) {
      alert(`Request failed: ${err.message}`)
    }
  }

  const handleCancelReturn = async returnId => {
    if (!confirm('Are you sure you want to cancel this return request?')) return
    try {
      await api(`/api/me/returns/${returnId}/cancel`, { method: 'POST' })
      loadData()
    } catch (err) {
      alert(err.message)
    }
  }

  // Handle review submission
  const handleSubmitReview = async e => {
    e.preventDefault()
    try {
      await api('/api/me/reviews', {
        method: 'POST',
        body: {
          productId: reviewModal.productId,
          rating: Number(reviewModal.rating),
          title: reviewModal.title,
          comment: reviewModal.comment,
          photoUrl: reviewModal.photoUrl || null,
        },
      })
      setReviewModal({
        open: false,
        productId: null,
        productName: '',
        rating: 5,
        title: '',
        comment: '',
        photoUrl: '',
      })
      loadData()
    } catch (err) {
      alert(`Review submission failed: ${err.message}`)
    }
  }

  // Address operations
  const handleSaveAddress = async e => {
    e.preventDefault()
    try {
      if (addressModal.id) {
        await api(`/api/me/addresses/${addressModal.id}`, {
          method: 'PUT',
          body: addressModal,
        })
      } else {
        await api('/api/me/addresses', {
          method: 'POST',
          body: addressModal,
        })
      }
      setAddressModal({
        open: false,
        id: null,
        fullName: '',
        phone: '',
        streetAddress: '',
        city: '',
        state: '',
        postalCode: '',
        isDefault: false,
      })
      loadData()
    } catch (err) {
      alert(err.message)
    }
  }

  const handleDeleteAddress = async id => {
    if (!confirm('Delete this address?')) return
    try {
      await api(`/api/me/addresses/${id}`, { method: 'DELETE' })
      loadData()
    } catch (err) {
      alert(err.message)
    }
  }

  const handleSetDefaultAddress = async id => {
    try {
      await api(`/api/me/addresses/${id}/default`, { method: 'PATCH' })
      loadData()
    } catch (err) {
      alert(err.message)
    }
  }

  // Profile updates
  const handleSaveProfile = async e => {
    e.preventDefault()
    try {
      await api('/api/me/profile', {
        method: 'PUT',
        body: { name: profileName, phone: profilePhone },
      })
      setProfileMsg({ type: 'success', text: 'Profile updated successfully.' })
    } catch (err) {
      setProfileMsg({ type: 'error', text: err.message })
    }
  }

  const handleChangePassword = async e => {
    e.preventDefault()
    try {
      await api('/api/me/change-password', {
        method: 'POST',
        body: { oldPassword, newPassword },
      })
      setPwMsg({ type: 'success', text: 'Password changed successfully.' })
      setOldPassword('')
      setNewPassword('')
    } catch (err) {
      setPwMsg({ type: 'error', text: err.message })
    }
  }

  return (
    <AnimatePresence>
      <div className="fixed inset-0 z-50 flex items-center justify-center p-2 sm:p-6">
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          onClick={onClose}
          className="absolute inset-0 bg-black/85 backdrop-blur-md"
        />

        <motion.div
          initial={{ opacity: 0, scale: 0.96 }}
          animate={{ opacity: 1, scale: 1 }}
          exit={{ opacity: 0, scale: 0.96 }}
          className="relative w-full max-w-5xl h-[90vh] bg-[#0c0c10] border border-neutral-800 rounded-2xl shadow-2xl overflow-hidden z-10 flex flex-col"
        >
          {/* Header */}
          <div className="p-5 border-b border-neutral-800/80 flex items-center justify-between shrink-0 bg-[#0e0e13]">
            <div className="flex items-center gap-3">
              <div className="w-9 h-9 rounded-full bg-neutral-800 flex items-center justify-center font-serif text-white text-sm border border-neutral-700">
                {user.name ? user.name[0].toUpperCase() : 'C'}
              </div>
              <div>
                <h2 className="text-base font-serif text-white tracking-wide">{user.name}</h2>
                <p className="text-[11px] font-mono text-neutral-400">{user.email}</p>
              </div>
            </div>

            <button
              onClick={onClose}
              className="p-2 text-neutral-400 hover:text-white rounded-lg hover:bg-neutral-800 transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Navigation Bar / Tabs */}
          <div className="flex border-b border-neutral-800 bg-[#0a0a0d] overflow-x-auto scrollbar-none shrink-0">
            {[
              { id: 'orders', label: 'My Orders', icon: Package },
              { id: 'wishlist', label: 'My Wishlist', icon: Heart },
              { id: 'returns', label: 'My Returns', icon: RotateCcw },
              { id: 'reviews', label: 'My Reviews', icon: Star },
              { id: 'addresses', label: 'My Addresses', icon: MapPin },
              { id: 'profile', label: 'Profile & Security', icon: Shield },
            ].map(t => {
              const Icon = t.icon
              const active = activeTab === t.id
              return (
                <button
                  key={t.id}
                  onClick={() => setActiveTab(t.id)}
                  className={`flex items-center gap-2 px-5 py-3.5 text-xs font-mono uppercase tracking-wider whitespace-nowrap transition-all border-b-2 ${
                    active
                      ? 'border-white text-white bg-neutral-800/30'
                      : 'border-transparent text-neutral-400 hover:text-neutral-200'
                  }`}
                >
                  <Icon className="w-3.5 h-3.5" />
                  <span>{t.label}</span>
                </button>
              )
            })}
          </div>

          {/* Main Body */}
          <div className="flex-1 overflow-y-auto p-5 sm:p-7 space-y-6">
            {loading && (
              <div className="flex items-center justify-center py-20 text-neutral-500 font-mono text-xs">
                Retrieving client dossier...
              </div>
            )}

            {/* TAB: ORDERS */}
            {!loading && activeTab === 'orders' && (
              <div className="space-y-4">
                {orders.length === 0 ? (
                  <div className="text-center py-20 border border-dashed border-neutral-800 rounded-2xl">
                    <Package className="w-8 h-8 text-neutral-600 mx-auto mb-2" />
                    <p className="text-sm font-serif text-neutral-300">No order history found</p>
                    <p className="text-xs text-neutral-500 font-mono mt-1">
                      Creations you acquire will appear in this private ledger.
                    </p>
                  </div>
                ) : (
                  orders.map(o => {
                    const isExpanded = expandedOrderId === o.id
                    const isPaid = o.paymentStatus === 'PAID'
                    const isCod = o.paymentMethod === 'COD'

                    return (
                      <div
                        key={o.id}
                        className="bg-neutral-900/60 border border-neutral-800/80 rounded-xl overflow-hidden transition-all hover:border-neutral-700/80"
                      >
                        {/* Summary Header */}
                        <div
                          onClick={() => setExpandedOrderId(isExpanded ? null : o.id)}
                          className="p-4 sm:p-5 flex flex-wrap items-center justify-between gap-4 cursor-pointer select-none"
                        >
                          <div className="space-y-1">
                            <div className="flex items-center gap-3">
                              <span className="font-mono text-xs text-white font-medium">
                                #{o.id}
                              </span>
                              <span className="text-neutral-600">·</span>
                              <span className="font-serif text-sm text-neutral-200">
                                {o.primaryProductName}
                              </span>
                              {o.itemCount > 1 && (
                                <span className="text-[10px] font-mono text-neutral-400 bg-neutral-800 px-2 py-0.5 rounded-full">
                                  +{o.itemCount - 1} more
                                </span>
                              )}
                            </div>
                            <p className="text-[11px] font-mono text-neutral-500">
                              Placed on {new Date(o.orderDate).toLocaleDateString()}
                            </p>
                          </div>

                          <div className="flex items-center gap-4">
                            <div className="text-right">
                              <p className="font-mono text-sm text-white font-semibold">
                                ₹{o.totalAmount.toLocaleString('en-IN')}
                              </p>
                              <p className="text-[10px] font-mono text-neutral-400">
                                {isPaid
                                  ? 'Paid via Online'
                                  : isCod
                                    ? 'Pay on Delivery'
                                    : 'Payment Pending'}
                              </p>
                            </div>

                            <span
                              className={`text-[10px] uppercase font-mono tracking-wider px-2.5 py-1 rounded-full border ${
                                o.status === 'DELIVERED'
                                  ? 'bg-emerald-950/40 border-emerald-800 text-emerald-400'
                                  : o.status === 'SHIPPED'
                                    ? 'bg-blue-950/40 border-blue-800 text-blue-400'
                                    : o.status === 'CONFIRMED'
                                      ? 'bg-amber-950/40 border-amber-800 text-amber-400'
                                      : 'bg-neutral-800 border-neutral-700 text-neutral-300'
                              }`}
                            >
                              {o.status}
                            </span>

                            {isExpanded ? (
                              <ChevronUp className="w-4 h-4 text-neutral-400" />
                            ) : (
                              <ChevronDown className="w-4 h-4 text-neutral-400" />
                            )}
                          </div>
                        </div>

                        {/* Expanded Details */}
                        {isExpanded && (
                          <div className="p-5 border-t border-neutral-800 bg-neutral-950/40 space-y-4">
                            {/* Tracker Progress Bar */}
                            <div className="py-2">
                              <div className="flex items-center justify-between mb-2">
                                <p className="text-[10px] font-mono uppercase tracking-widest text-neutral-500">
                                  Fulfillment Tracker · Tracking #
                                  {o.trackingNumber || `STY-EXP-${800000 + o.id}`}
                                </p>
                                <div className="flex items-center gap-2">
                                  <button
                                    type="button"
                                    onClick={e => {
                                      e.stopPropagation()
                                      downloadOrderInvoice(o.id, { isAuthenticated: true }).catch(
                                        () => {}
                                      )
                                    }}
                                    className="px-3 py-1 border border-neutral-700 text-neutral-200 font-mono text-[10px] uppercase tracking-wider rounded-lg hover:border-white hover:text-white transition-colors"
                                  >
                                    GST Invoice (PDF)
                                  </button>
                                  <button
                                    onClick={e => {
                                      e.stopPropagation()
                                      if (onTrackOrder) onTrackOrder(o.id)
                                    }}
                                    className="flex items-center gap-1.5 px-3 py-1 bg-white text-black font-mono text-[10px] uppercase font-bold tracking-wider rounded-lg hover:bg-neutral-200 transition-colors shadow"
                                  >
                                    <Truck className="w-3 h-3" />
                                    Live Shipment Map
                                  </button>
                                </div>
                              </div>
                              <div className="flex items-center justify-between text-[11px] font-mono text-neutral-400">
                                {['PLACED', 'CONFIRMED', 'PACKED', 'SHIPPED', 'DELIVERED'].map(
                                  (step, idx) => {
                                    const steps = [
                                      'PLACED',
                                      'CONFIRMED',
                                      'PACKED',
                                      'SHIPPED',
                                      'DELIVERED',
                                    ]
                                    const currentIdx = steps.indexOf(o.status)
                                    const passed = currentIdx >= idx
                                    return (
                                      <div
                                        key={step}
                                        className="flex flex-col items-center gap-1.5 flex-1"
                                      >
                                        <div
                                          className={`w-3.5 h-3.5 rounded-full border-2 ${
                                            passed
                                              ? 'bg-white border-white'
                                              : 'bg-neutral-900 border-neutral-700'
                                          }`}
                                        />
                                        <span
                                          className={passed ? 'text-white' : 'text-neutral-600'}
                                        >
                                          {step}
                                        </span>
                                      </div>
                                    )
                                  }
                                )}
                              </div>
                            </div>

                            {/* Pay Now Button if unpaid */}
                            {!isPaid && !isCod && o.status !== 'CANCELLED' && onPayNow && (
                              <div className="p-3 bg-amber-950/30 border border-amber-800/40 rounded-xl flex items-center justify-between">
                                <span className="text-xs text-amber-300 font-mono">
                                  Payment is required to confirm processing.
                                </span>
                                <button
                                  onClick={() => onPayNow({ id: o.id, total: o.totalAmount })}
                                  className="px-4 py-1.5 bg-amber-400 text-black font-mono text-xs uppercase font-medium rounded-lg hover:bg-amber-300 transition-colors"
                                >
                                  Pay Now
                                </button>
                              </div>
                            )}

                            {/* Items List */}
                            <div className="space-y-3 pt-2">
                              <p className="text-[10px] font-mono uppercase tracking-widest text-neutral-500">
                                Acquired Pieces
                              </p>
                              {o.items.map(item => (
                                <div
                                  key={item.id}
                                  className="flex items-center justify-between p-3 bg-neutral-900/80 rounded-xl border border-neutral-800"
                                >
                                  <div className="flex items-center gap-3">
                                    {item.imageUrl && (
                                      <img
                                        src={item.imageUrl}
                                        alt={item.productName}
                                        className="w-12 h-14 object-cover rounded-lg border border-neutral-800"
                                      />
                                    )}
                                    <div>
                                      <h4 className="text-xs font-serif text-white">
                                        {item.productName}
                                      </h4>
                                      <p className="text-[11px] font-mono text-neutral-400 mt-0.5">
                                        Size: {item.size || 'M'} · Colour: {item.color || 'Default'}{' '}
                                        · Qty: {item.quantity}
                                      </p>
                                    </div>
                                  </div>

                                  <div className="flex items-center gap-3">
                                    <span className="font-mono text-xs text-white">
                                      ₹{item.lineTotal.toLocaleString('en-IN')}
                                    </span>

                                    {/* Return / Exchange Button if eligible */}
                                    {o.isReturnEligible && !item.hasReturnRequest && (
                                      <button
                                        onClick={() =>
                                          setReturnModal({
                                            open: true,
                                            order: o,
                                            item,
                                            requestType: 'RETURN',
                                            reasonCategory: 'WRONG_SIZE',
                                            reason: '',
                                            quantity: item.quantity,
                                            exchangeSize:
                                              item.size === 'M'
                                                ? 'L'
                                                : item.size === 'S'
                                                  ? 'M'
                                                  : 'XL',
                                            exchangeColor: item.color || '',
                                            photoUrl: '',
                                          })
                                        }
                                        className="text-[10px] font-mono uppercase tracking-wider text-neutral-300 hover:text-white px-2.5 py-1 bg-neutral-900 border border-neutral-700 rounded-lg hover:border-neutral-500 transition-colors flex items-center gap-1.5"
                                      >
                                        <RotateCcw className="w-3 h-3 text-neutral-400" />
                                        Return / Exchange
                                      </button>
                                    )}

                                    {/* Review Button if delivered */}
                                    {o.status === 'DELIVERED' && !item.hasReview && (
                                      <button
                                        onClick={() =>
                                          setReviewModal({
                                            open: true,
                                            productId: item.productId,
                                            productName: item.productName,
                                            rating: 5,
                                            title: '',
                                            comment: '',
                                          })
                                        }
                                        className="text-[10px] font-mono uppercase tracking-wider text-amber-400 hover:text-amber-300 px-2 py-1 border border-amber-800/60 rounded transition-colors"
                                      >
                                        Review
                                      </button>
                                    )}
                                  </div>
                                </div>
                              ))}
                            </div>

                            {/* Delivery Address */}
                            <div className="pt-2 text-xs text-neutral-400 font-mono">
                              <span className="text-neutral-500 uppercase tracking-widest text-[10px] block mb-1">
                                Delivery Address
                              </span>
                              {o.deliveryAddress} · Recipient: {o.customerName} ({o.phoneNumber})
                            </div>
                          </div>
                        )}
                      </div>
                    )
                  })
                )}
              </div>
            )}

            {/* TAB: WISHLIST */}
            {!loading && activeTab === 'wishlist' && (
              <div>
                {wishlistItems.length === 0 ? (
                  <div className="text-center py-20 border border-dashed border-neutral-800 rounded-2xl">
                    <Heart className="w-8 h-8 text-neutral-600 mx-auto mb-2" />
                    <p className="text-sm font-serif text-neutral-300">Your wishlist is empty</p>
                    <p className="text-xs text-neutral-500 font-mono mt-1">
                      Save pieces with the heart icon to curate your personal stylebook.
                    </p>
                  </div>
                ) : (
                  <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-5">
                    {wishlistItems.map(p => (
                      <div
                        key={p.id}
                        className="bg-neutral-900/60 border border-neutral-800 rounded-xl overflow-hidden group hover:border-neutral-700 transition-all flex flex-col justify-between"
                      >
                        <div
                          className="relative aspect-[3/4] cursor-pointer overflow-hidden"
                          onClick={() => {
                            if (onOpenProduct) onOpenProduct(p.id)
                          }}
                        >
                          <img
                            src={p.imageUrl}
                            alt={p.name}
                            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                          />
                          <button
                            onClick={e => {
                              e.stopPropagation()
                              toggleWishlist(p.id)
                              setWishlistItems(prev => prev.filter(i => i.id !== p.id))
                            }}
                            className="absolute top-2.5 right-2.5 p-2 rounded-full bg-black/60 text-red-400 hover:bg-black/90 transition-colors"
                          >
                            <Heart className="w-4 h-4 fill-current" />
                          </button>
                        </div>

                        <div className="p-4 space-y-2">
                          <p className="text-[10px] font-mono uppercase tracking-widest text-neutral-400">
                            {p.brand || 'Atelier'}
                          </p>
                          <h4
                            onClick={() => onOpenProduct && onOpenProduct(p.id)}
                            className="font-serif text-sm text-white line-clamp-1 cursor-pointer hover:underline"
                          >
                            {p.name}
                          </h4>
                          <p className="font-mono text-xs text-white">
                            ₹{Number(p.price).toLocaleString('en-IN')}
                          </p>

                          <button
                            onClick={() => addToCart({ product: p, quantity: 1 })}
                            className="w-full py-2 bg-neutral-800 hover:bg-white hover:text-black text-white text-[10px] font-mono uppercase tracking-widest rounded-lg transition-colors"
                          >
                            Move to Bag
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* TAB: RETURNS & EXCHANGES */}
            {!loading && activeTab === 'returns' && (
              <div className="space-y-4">
                {returns.length === 0 ? (
                  <div className="text-center py-20 border border-dashed border-neutral-800 rounded-2xl">
                    <RotateCcw className="w-8 h-8 text-neutral-600 mx-auto mb-2" />
                    <p className="text-sm font-serif text-neutral-300">
                      No return or exchange requests
                    </p>
                    <p className="text-xs text-neutral-500 font-mono mt-1">
                      Delivered creations within 30 days are eligible for effortless return or size
                      exchange.
                    </p>
                  </div>
                ) : (
                  returns.map(r => (
                    <div
                      key={r.id}
                      className="p-5 bg-neutral-900/60 border border-neutral-800 rounded-xl flex flex-wrap items-center justify-between gap-4"
                    >
                      <div className="flex items-start gap-4">
                        {r.productImage && (
                          <img
                            src={r.productImage}
                            alt={r.productName}
                            className="w-16 h-20 object-cover rounded-lg border border-neutral-800 shrink-0"
                          />
                        )}
                        <div className="space-y-1.5">
                          <div className="flex items-center gap-2 flex-wrap">
                            <span className="font-mono text-xs text-neutral-400">REQ-{r.id}</span>
                            <span className="text-neutral-600">·</span>
                            <span
                              className={`text-[10px] font-mono uppercase px-2 py-0.5 rounded border ${
                                r.requestType === 'EXCHANGE'
                                  ? 'bg-purple-950/60 border-purple-800 text-purple-300'
                                  : 'bg-blue-950/60 border-blue-800 text-blue-300'
                              }`}
                            >
                              {r.requestType === 'EXCHANGE' ? 'Size Exchange' : 'Return for Refund'}
                            </span>
                            <span className="text-neutral-600">·</span>
                            <h4 className="font-serif text-sm text-white">{r.productName}</h4>
                          </div>

                          <div className="text-xs text-neutral-400 font-mono space-y-1">
                            <p>
                              Original:{' '}
                              <span className="text-neutral-200">{r.size || 'Standard'}</span> /{' '}
                              <span className="text-neutral-200">{r.color || 'Standard'}</span>{' '}
                              (Qty: {r.quantity})
                            </p>
                            {r.requestType === 'EXCHANGE' && (
                              <p className="text-purple-300">
                                ↺ Requested Exchange Size:{' '}
                                <strong className="text-white font-bold">{r.exchangeSize}</strong>
                                {r.exchangeColor ? ` (${r.exchangeColor})` : ''}
                              </p>
                            )}
                            <p className="text-neutral-300">
                              Reason:{' '}
                              <span className="text-neutral-400">
                                [{r.reasonCategory || 'General'}] {r.reason}
                              </span>
                            </p>
                          </div>

                          {/* Attached Photo Evidence Thumbnail */}
                          {r.photoUrl && (
                            <div className="pt-1 flex items-center gap-2">
                              <span className="text-[10px] font-mono text-neutral-500 uppercase tracking-wider">
                                Photo Evidence:
                              </span>
                              <a
                                href={r.photoUrl}
                                target="_blank"
                                rel="noreferrer"
                                className="inline-block relative group"
                              >
                                <img
                                  src={r.photoUrl}
                                  alt="Evidence"
                                  className="w-9 h-9 object-cover rounded border border-neutral-700 hover:border-white transition-colors"
                                />
                              </a>
                            </div>
                          )}

                          {r.refundAmount > 0 && (
                            <p className="text-xs font-mono text-emerald-400">
                              Estimated Refund: ₹{Number(r.refundAmount).toLocaleString('en-IN')} (
                              {r.refundStatus || 'PENDING'})
                            </p>
                          )}

                          <p className="text-[10px] text-neutral-500 font-mono">
                            Requested {new Date(r.requestedAt).toLocaleDateString()}
                          </p>

                          {r.adminNote && (
                            <div className="p-2 rounded bg-neutral-950/80 border border-neutral-800 text-xs font-mono text-amber-300">
                              <span className="text-[10px] uppercase tracking-wider text-neutral-500 block">
                                Atelier Review Feedback
                              </span>
                              {r.adminNote}
                            </div>
                          )}
                        </div>
                      </div>

                      <div className="flex flex-col sm:items-end gap-2 shrink-0">
                        <span
                          className={`text-xs font-mono uppercase px-3 py-1 rounded-full border text-center ${
                            r.status === 'REFUNDED' || r.status === 'EXCHANGED'
                              ? 'bg-emerald-950/50 border-emerald-800 text-emerald-300'
                              : r.status === 'APPROVED'
                                ? 'bg-blue-950/50 border-blue-800 text-blue-300'
                                : r.status === 'REJECTED'
                                  ? 'bg-red-950/50 border-red-800 text-red-400'
                                  : r.status === 'CANCELLED'
                                    ? 'bg-neutral-800 border-neutral-700 text-neutral-500'
                                    : 'bg-amber-950/50 border-amber-800 text-amber-300'
                          }`}
                        >
                          {r.status}
                        </span>

                        {r.refundStatus && r.requestType === 'RETURN' && (
                          <span className="text-[10px] font-mono text-neutral-400">
                            Refund: <strong className="text-neutral-200">{r.refundStatus}</strong>
                          </span>
                        )}

                        {r.status === 'REQUESTED' && (
                          <button
                            onClick={() => handleCancelReturn(r.id)}
                            className="text-xs text-neutral-400 hover:text-red-400 font-mono uppercase underline mt-1"
                          >
                            Cancel Request
                          </button>
                        )}
                      </div>
                    </div>
                  ))
                )}
              </div>
            )}

            {/* TAB: REVIEWS */}
            {!loading && activeTab === 'reviews' && (
              <div className="space-y-6">
                {pendingReviews.length > 0 && (
                  <div className="p-4 bg-amber-950/20 border border-amber-800/40 rounded-xl space-y-3">
                    <h3 className="text-xs uppercase font-mono tracking-widest text-amber-400 flex items-center gap-2">
                      <Star className="w-3.5 h-3.5" />
                      Pending Client Reviews
                    </h3>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                      {pendingReviews.map(pr => (
                        <div
                          key={pr.productId}
                          className="flex items-center justify-between p-3 bg-neutral-900/90 rounded-lg border border-neutral-800"
                        >
                          <div className="flex items-center gap-3">
                            {pr.productImage && (
                              <img
                                src={pr.productImage}
                                alt={pr.productName}
                                className="w-10 h-12 object-cover rounded border border-neutral-800"
                              />
                            )}
                            <div>
                              <p className="text-xs font-serif text-white line-clamp-1">
                                {pr.productName}
                              </p>
                              <p className="text-[10px] font-mono text-neutral-500">
                                Delivered in order #{pr.orderId}
                              </p>
                            </div>
                          </div>
                          <button
                            onClick={() =>
                              setReviewModal({
                                open: true,
                                productId: pr.productId,
                                productName: pr.productName,
                                rating: 5,
                                title: '',
                                comment: '',
                              })
                            }
                            className="px-3 py-1 bg-amber-400 text-black text-[10px] font-mono uppercase font-medium rounded hover:bg-amber-300"
                          >
                            Review
                          </button>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                <div className="space-y-4">
                  <h3 className="text-xs uppercase font-mono tracking-widest text-neutral-400">
                    Your Published Reviews ({reviews.length})
                  </h3>
                  {reviews.length === 0 ? (
                    <div className="text-center py-12 border border-dashed border-neutral-800 rounded-xl text-neutral-500 font-mono text-xs">
                      You have not shared reviews yet.
                    </div>
                  ) : (
                    reviews.map(rev => (
                      <div
                        key={rev.id}
                        className="p-4 bg-neutral-900/60 border border-neutral-800 rounded-xl space-y-2.5"
                      >
                        <div className="flex items-center justify-between">
                          <h4 className="font-serif text-sm text-white">{rev.productName}</h4>
                          <div className="flex items-center gap-1 text-amber-400">
                            {[1, 2, 3, 4, 5].map(s => (
                              <Star
                                key={s}
                                className={`w-3.5 h-3.5 ${
                                  s <= rev.rating ? 'fill-amber-400' : 'text-neutral-700'
                                }`}
                              />
                            ))}
                          </div>
                        </div>
                        {rev.title && (
                          <p className="text-xs font-semibold text-neutral-300">{rev.title}</p>
                        )}
                        <p className="text-xs text-neutral-400 font-mono">"{rev.comment}"</p>

                        {/* Customer Photo Attachment Preview */}
                        {rev.photoUrl && (
                          <div className="pt-1 flex items-center gap-2">
                            <a href={rev.photoUrl} target="_blank" rel="noreferrer">
                              <img
                                src={rev.photoUrl}
                                alt="Client review upload"
                                className="w-16 h-16 object-cover rounded-lg border border-neutral-700 hover:border-amber-400 transition-colors"
                              />
                            </a>
                            <span className="text-[10px] font-mono text-neutral-500">
                              Customer Photo Evidence
                            </span>
                          </div>
                        )}

                        <div className="flex items-center justify-between pt-1 text-[10px] font-mono text-neutral-500">
                          <span className="inline-flex items-center gap-1 text-emerald-400">
                            <CheckCircle className="w-3 h-3" />
                            Verified Atelier Purchase
                          </span>
                          <span>{new Date(rev.createdAt).toLocaleDateString()}</span>
                        </div>
                      </div>
                    ))
                  )}
                </div>
              </div>
            )}

            {/* TAB: ADDRESSES */}
            {!loading && activeTab === 'addresses' && (
              <div className="space-y-5">
                <div className="flex items-center justify-between">
                  <p className="text-xs font-mono uppercase tracking-widest text-neutral-400">
                    Saved Addresses ({addresses.length})
                  </p>
                  <button
                    onClick={() =>
                      setAddressModal({
                        open: true,
                        id: null,
                        fullName: user.name || '',
                        phone: user.phone || '',
                        streetAddress: '',
                        city: '',
                        state: '',
                        postalCode: '',
                        isDefault: addresses.length === 0,
                      })
                    }
                    className="flex items-center gap-1.5 px-3.5 py-2 bg-white text-black font-mono text-xs uppercase tracking-wider rounded-lg hover:bg-neutral-200 transition-colors"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    Add Address
                  </button>
                </div>

                {addresses.length === 0 ? (
                  <div className="text-center py-20 border border-dashed border-neutral-800 rounded-2xl text-neutral-500 font-mono text-xs">
                    No delivery destinations configured. Add an address for expedited checkout.
                  </div>
                ) : (
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    {addresses.map(a => (
                      <div
                        key={a.id}
                        className={`p-5 rounded-xl border relative space-y-2 ${
                          a.isDefault
                            ? 'bg-neutral-900/90 border-white/40'
                            : 'bg-neutral-900/40 border-neutral-800'
                        }`}
                      >
                        <div className="flex items-center justify-between">
                          <h4 className="font-serif text-sm text-white">{a.fullName}</h4>
                          {a.isDefault && (
                            <span className="text-[9px] font-mono uppercase tracking-widest bg-white text-black px-2 py-0.5 rounded">
                              Default
                            </span>
                          )}
                        </div>

                        <p className="text-xs text-neutral-400 font-mono">{a.streetAddress}</p>
                        <p className="text-xs text-neutral-400 font-mono">
                          {a.city}, {a.state} - {a.postalCode}
                        </p>
                        <p className="text-xs text-neutral-400 font-mono">Phone: {a.phone}</p>

                        <div className="flex items-center gap-3 pt-3 border-t border-neutral-800/80">
                          {!a.isDefault && (
                            <button
                              onClick={() => handleSetDefaultAddress(a.id)}
                              className="text-[11px] font-mono text-neutral-400 hover:text-white uppercase tracking-wider transition-colors"
                            >
                              Make Default
                            </button>
                          )}
                          <button
                            onClick={() => setAddressModal({ open: true, ...a })}
                            className="text-[11px] font-mono text-neutral-400 hover:text-white uppercase tracking-wider transition-colors"
                          >
                            Edit
                          </button>
                          <button
                            onClick={() => handleDeleteAddress(a.id)}
                            className="text-[11px] font-mono text-red-400 hover:text-red-300 uppercase tracking-wider transition-colors ml-auto"
                          >
                            Delete
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* TAB: PROFILE & SECURITY */}
            {!loading && activeTab === 'profile' && (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
                {/* Personal Information */}
                <form
                  onSubmit={handleSaveProfile}
                  className="p-6 bg-neutral-900/60 border border-neutral-800 rounded-xl space-y-4"
                >
                  <h3 className="text-xs uppercase font-mono tracking-widest text-white border-b border-neutral-800 pb-2">
                    Client Details
                  </h3>

                  {profileMsg && (
                    <div
                      className={`p-3 rounded-lg text-xs font-mono ${
                        profileMsg.type === 'success'
                          ? 'bg-emerald-950/40 border border-emerald-800 text-emerald-300'
                          : 'bg-red-950/40 border border-red-800 text-red-300'
                      }`}
                    >
                      {profileMsg.text}
                    </div>
                  )}

                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase tracking-wider text-neutral-400">
                      Full Name
                    </label>
                    <input
                      type="text"
                      required
                      value={profileName}
                      onChange={e => setProfileName(e.target.value)}
                      className="w-full px-3.5 py-2.5 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white focus:outline-none focus:border-neutral-600"
                    />
                  </div>

                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase tracking-wider text-neutral-400">
                      Email Address
                    </label>
                    <input
                      type="email"
                      disabled
                      value={user.email}
                      className="w-full px-3.5 py-2.5 bg-neutral-950/50 border border-neutral-900 rounded-lg text-sm text-neutral-500 cursor-not-allowed"
                    />
                  </div>

                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase tracking-wider text-neutral-400">
                      Phone Number
                    </label>
                    <input
                      type="tel"
                      value={profilePhone}
                      onChange={e => setProfilePhone(e.target.value)}
                      placeholder="9876543210"
                      className="w-full px-3.5 py-2.5 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white focus:outline-none focus:border-neutral-600"
                    />
                  </div>

                  <button
                    type="submit"
                    className="w-full py-2.5 bg-white text-black font-mono text-xs uppercase tracking-wider rounded-lg hover:bg-neutral-200 transition-colors"
                  >
                    Save Changes
                  </button>
                </form>

                {/* Password / Security */}
                <form
                  onSubmit={handleChangePassword}
                  className="p-6 bg-neutral-900/60 border border-neutral-800 rounded-xl space-y-4"
                >
                  <h3 className="text-xs uppercase font-mono tracking-widest text-white border-b border-neutral-800 pb-2">
                    Access & Credentials
                  </h3>

                  {pwMsg && (
                    <div
                      className={`p-3 rounded-lg text-xs font-mono ${
                        pwMsg.type === 'success'
                          ? 'bg-emerald-950/40 border border-emerald-800 text-emerald-300'
                          : 'bg-red-950/40 border border-red-800 text-red-300'
                      }`}
                    >
                      {pwMsg.text}
                    </div>
                  )}

                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase tracking-wider text-neutral-400">
                      Current Password
                    </label>
                    <input
                      type="password"
                      required
                      value={oldPassword}
                      onChange={e => setOldPassword(e.target.value)}
                      className="w-full px-3.5 py-2.5 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white focus:outline-none focus:border-neutral-600"
                    />
                  </div>

                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase tracking-wider text-neutral-400">
                      New Password (min 6 characters)
                    </label>
                    <input
                      type="password"
                      required
                      value={newPassword}
                      onChange={e => setNewPassword(e.target.value)}
                      className="w-full px-3.5 py-2.5 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white focus:outline-none focus:border-neutral-600"
                    />
                  </div>

                  <button
                    type="submit"
                    className="w-full py-2.5 bg-neutral-800 hover:bg-neutral-700 text-white font-mono text-xs uppercase tracking-wider rounded-lg transition-colors"
                  >
                    Update Password
                  </button>

                  <div className="pt-4 border-t border-neutral-800 space-y-2.5">
                    <button
                      type="button"
                      onClick={() => {
                        logout()
                        onClose()
                      }}
                      className="w-full py-2 text-xs font-mono text-neutral-300 hover:text-white uppercase tracking-wider border border-neutral-700 rounded-lg hover:bg-neutral-800 transition-colors"
                    >
                      Sign Out of StyleStore
                    </button>
                    <button
                      type="button"
                      onClick={async () => {
                        if (
                          !window.confirm(
                            'Permanently erase your account, saved addresses, and personal data under the DPDP Act? This cannot be undone.'
                          )
                        )
                          return
                        try {
                          await api('/api/me/account', { method: 'DELETE' })
                          await logout()
                          onClose()
                        } catch (err) {
                          alert(err.message || 'Account deletion failed.')
                        }
                      }}
                      className="w-full py-2 text-xs font-mono text-red-400 hover:text-red-300 uppercase tracking-wider border border-red-900/50 rounded-lg hover:bg-red-950/20 transition-colors"
                    >
                      Delete My Account &amp; Data (DPDP Act)
                    </button>
                  </div>
                </form>
              </div>
            )}
          </div>
        </motion.div>

        {/* RETURN & EXCHANGE REQUEST SUB-MODAL */}
        {returnModal.open && (
          <div className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/85 backdrop-blur-sm animate-in fade-in duration-150">
            <div className="w-full max-w-lg bg-[#0e0e12] border border-neutral-800 rounded-2xl p-6 space-y-4 max-h-[90vh] overflow-y-auto">
              <div className="flex items-center justify-between border-b border-neutral-800 pb-3">
                <div>
                  <span className="text-[10px] font-mono uppercase tracking-widest text-neutral-400">
                    Atelier Concierge
                  </span>
                  <h3 className="font-serif text-lg font-bold text-white">
                    Return or Size Exchange
                  </h3>
                </div>
                <button
                  onClick={() =>
                    setReturnModal({
                      open: false,
                      order: null,
                      item: null,
                      requestType: 'RETURN',
                      reasonCategory: 'WRONG_SIZE',
                      reason: '',
                      quantity: 1,
                      exchangeSize: 'L',
                      exchangeColor: '',
                      photoUrl: '',
                    })
                  }
                  className="p-1 rounded text-neutral-400 hover:text-white hover:bg-neutral-800 transition-colors"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              {/* Garment Snapshot */}
              <div className="p-3 bg-neutral-900/80 border border-neutral-800 rounded-xl flex items-center gap-3">
                {returnModal.item?.imageUrl && (
                  <img
                    src={returnModal.item.imageUrl}
                    alt=""
                    className="w-12 h-14 object-cover rounded border border-neutral-800"
                  />
                )}
                <div className="text-xs font-mono">
                  <p className="font-serif text-white font-bold">{returnModal.item?.productName}</p>
                  <p className="text-neutral-400 text-[11px]">
                    Purchased Size:{' '}
                    <span className="text-white">{returnModal.item?.size || 'Standard'}</span> ·
                    Color:{' '}
                    <span className="text-white">{returnModal.item?.color || 'Standard'}</span> ·
                    Max Qty: {returnModal.item?.quantity}
                  </p>
                </div>
              </div>

              <form onSubmit={handleSubmitReturn} className="space-y-4">
                {/* 1. Request Type Selector (Return vs Exchange) */}
                <div className="space-y-1.5">
                  <label className="text-[10px] font-mono uppercase tracking-wider text-neutral-400">
                    Resolution Type
                  </label>
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      type="button"
                      onClick={() => setReturnModal({ ...returnModal, requestType: 'RETURN' })}
                      className={`py-2 px-3 rounded-lg border text-xs font-mono tracking-wider transition-all ${
                        returnModal.requestType === 'RETURN'
                          ? 'bg-white text-black font-bold border-white'
                          : 'bg-neutral-900 border-neutral-800 text-neutral-400 hover:text-white'
                      }`}
                    >
                      Return for Refund
                    </button>
                    <button
                      type="button"
                      onClick={() => setReturnModal({ ...returnModal, requestType: 'EXCHANGE' })}
                      className={`py-2 px-3 rounded-lg border text-xs font-mono tracking-wider transition-all ${
                        returnModal.requestType === 'EXCHANGE'
                          ? 'bg-purple-600 text-white font-bold border-purple-500'
                          : 'bg-neutral-900 border-neutral-800 text-neutral-400 hover:text-white'
                      }`}
                    >
                      Exchange Size / Color
                    </button>
                  </div>
                </div>

                {/* 2. Exchange Configuration (Shown only for Exchange) */}
                {returnModal.requestType === 'EXCHANGE' && (
                  <div className="p-3 bg-purple-950/20 border border-purple-900/40 rounded-xl space-y-3">
                    <span className="text-[10px] font-mono uppercase tracking-widest text-purple-300 block">
                      Target Exchange Specifications
                    </span>

                    <div className="grid grid-cols-2 gap-3">
                      <div>
                        <label className="text-[10px] font-mono text-neutral-400 block mb-1">
                          Select Desired Size
                        </label>
                        <select
                          value={returnModal.exchangeSize}
                          onChange={e =>
                            setReturnModal({ ...returnModal, exchangeSize: e.target.value })
                          }
                          className="w-full px-3 py-2 bg-neutral-900 border border-purple-800/80 rounded-lg text-xs font-mono text-white focus:outline-none"
                        >
                          {['XS', 'S', 'M', 'L', 'XL', 'XXL'].map(sz => (
                            <option key={sz} value={sz}>
                              {sz}
                            </option>
                          ))}
                        </select>
                      </div>

                      <div>
                        <label className="text-[10px] font-mono text-neutral-400 block mb-1">
                          Alternative Color (Optional)
                        </label>
                        <input
                          type="text"
                          placeholder="e.g. Midnight Black, Charcoal"
                          value={returnModal.exchangeColor}
                          onChange={e =>
                            setReturnModal({ ...returnModal, exchangeColor: e.target.value })
                          }
                          className="w-full px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-lg text-xs font-mono text-white focus:outline-none"
                        />
                      </div>
                    </div>
                  </div>
                )}

                {/* 3. Reason Category Dropdown */}
                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400">
                    Primary Reason
                  </label>
                  <select
                    value={returnModal.reasonCategory}
                    onChange={e =>
                      setReturnModal({ ...returnModal, reasonCategory: e.target.value })
                    }
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-xs font-mono text-white focus:outline-none focus:border-neutral-600"
                  >
                    <option value="WRONG_SIZE">The garment doesn't fit / Wrong size</option>
                    <option value="DAMAGED_PRODUCT">Damaged or defective creation received</option>
                    <option value="DEFECTIVE_FABRIC">Fabric / stitching imperfection</option>
                    <option value="NOT_AS_DESCRIBED">
                      Item differs from photographic presentation
                    </option>
                    <option value="STYLE_NOT_SUITABLE">
                      Fit or cut does not flatter preference
                    </option>
                    <option value="OTHER">Other specific inquiries</option>
                  </select>
                </div>

                {/* 4. Detailed Description / Reason */}
                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400">
                    Detailed Remarks
                  </label>
                  <textarea
                    required
                    rows="2"
                    value={returnModal.reason}
                    onChange={e => setReturnModal({ ...returnModal, reason: e.target.value })}
                    placeholder="Describe the issue with the fit, seam, or packaging..."
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-xs text-white focus:outline-none focus:border-neutral-600 font-mono"
                  />
                </div>

                {/* 5. Photo Upload / URL Attachment */}
                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400 flex items-center justify-between">
                    <span>Upload Product Photo (Evidence URL or Upload)</span>
                    <span className="text-neutral-500">Required for damage / defect</span>
                  </label>
                  <div className="space-y-2">
                    <input
                      type="url"
                      placeholder="Paste image link (e.g. https://images.unsplash.com/...)"
                      value={returnModal.photoUrl}
                      onChange={e => setReturnModal({ ...returnModal, photoUrl: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-xs text-white focus:outline-none focus:border-neutral-600 font-mono"
                    />
                    {/* Fast file-to-data-URL helper */}
                    <div className="flex items-center gap-2">
                      <input
                        type="file"
                        accept="image/*"
                        id="returnPhotoFileInput"
                        className="hidden"
                        onChange={e => {
                          const file = e.target.files?.[0]
                          if (file) {
                            const reader = new FileReader()
                            reader.onload = () => {
                              setReturnModal({ ...returnModal, photoUrl: reader.result })
                            }
                            reader.readAsDataURL(file)
                          }
                        }}
                      />
                      <label
                        htmlFor="returnPhotoFileInput"
                        className="cursor-pointer px-3 py-1.5 bg-neutral-900 border border-neutral-800 hover:border-neutral-600 rounded-md text-[10px] font-mono text-neutral-300 hover:text-white transition-colors"
                      >
                        Browse from Device...
                      </label>
                      {returnModal.photoUrl && (
                        <span className="text-[10px] font-mono text-emerald-400">
                          ✓ Photo attached
                        </span>
                      )}
                    </div>
                  </div>

                  {returnModal.photoUrl && (
                    <div className="pt-2">
                      <img
                        src={returnModal.photoUrl}
                        alt="Preview"
                        className="w-20 h-20 object-cover rounded-lg border border-neutral-700"
                      />
                    </div>
                  )}
                </div>

                {/* 6. Quantity */}
                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400">
                    Units to Return/Exchange
                  </label>
                  <input
                    type="number"
                    min="1"
                    max={returnModal.item?.quantity || 1}
                    value={returnModal.quantity}
                    onChange={e => setReturnModal({ ...returnModal, quantity: e.target.value })}
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-xs font-mono text-white"
                  />
                </div>

                <button
                  type="submit"
                  className="w-full py-3 bg-white text-black font-mono font-bold text-xs uppercase tracking-wider rounded-lg hover:bg-neutral-200 transition-colors shadow-lg shadow-white/5"
                >
                  Submit {returnModal.requestType === 'EXCHANGE' ? 'Exchange' : 'Return'} Request
                </button>
              </form>
            </div>
          </div>
        )}

        {/* REVIEW SUB-MODAL */}
        {reviewModal.open && (
          <div className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/80">
            <div className="w-full max-w-md bg-neutral-900 border border-neutral-800 rounded-2xl p-6 space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="font-serif text-base text-white">Review Creation</h3>
                <button
                  onClick={() =>
                    setReviewModal({
                      open: false,
                      productId: null,
                      productName: '',
                      rating: 5,
                      title: '',
                      comment: '',
                    })
                  }
                  className="text-neutral-400 hover:text-white"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <p className="text-xs text-neutral-400 font-mono">{reviewModal.productName}</p>

              <form onSubmit={handleSubmitReview} className="space-y-4">
                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400">
                    Star Rating
                  </label>
                  <div className="flex items-center gap-2">
                    {[1, 2, 3, 4, 5].map(star => (
                      <button
                        type="button"
                        key={star}
                        onClick={() => setReviewModal({ ...reviewModal, rating: star })}
                        className="p-1"
                      >
                        <Star
                          className={`w-6 h-6 ${
                            star <= reviewModal.rating
                              ? 'text-amber-400 fill-amber-400'
                              : 'text-neutral-600'
                          }`}
                        />
                      </button>
                    ))}
                  </div>
                </div>

                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400">Title</label>
                  <input
                    type="text"
                    value={reviewModal.title}
                    onChange={e => setReviewModal({ ...reviewModal, title: e.target.value })}
                    placeholder="Exceptional drape and craftsmanship"
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                  />
                </div>

                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400">
                    Detailed Feedback
                  </label>
                  <textarea
                    required
                    rows="3"
                    value={reviewModal.comment}
                    onChange={e => setReviewModal({ ...reviewModal, comment: e.target.value })}
                    placeholder="Share your experience regarding texture, fit, and elegance..."
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                  />
                </div>

                {/* Customer Photo Upload / URL Attachment */}
                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400 flex items-center justify-between">
                    <span>Customer Photo (Optional)</span>
                    <span className="text-neutral-500">Showcase your fit</span>
                  </label>
                  <div className="space-y-2">
                    <input
                      type="url"
                      placeholder="Paste image URL (https://...)"
                      value={reviewModal.photoUrl}
                      onChange={e => setReviewModal({ ...reviewModal, photoUrl: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-xs text-white focus:outline-none focus:border-neutral-600 font-mono"
                    />
                    <div className="flex items-center gap-2">
                      <input
                        type="file"
                        accept="image/*"
                        id="reviewPhotoFileInput"
                        className="hidden"
                        onChange={e => {
                          const file = e.target.files?.[0]
                          if (file) {
                            const reader = new FileReader()
                            reader.onload = () => {
                              setReviewModal({ ...reviewModal, photoUrl: reader.result })
                            }
                            reader.readAsDataURL(file)
                          }
                        }}
                      />
                      <label
                        htmlFor="reviewPhotoFileInput"
                        className="cursor-pointer px-3 py-1.5 bg-neutral-900 border border-neutral-800 hover:border-neutral-600 rounded-md text-[10px] font-mono text-neutral-300 hover:text-white transition-colors"
                      >
                        Browse from Device...
                      </label>
                      {reviewModal.photoUrl && (
                        <span className="text-[10px] font-mono text-emerald-400">
                          ✓ Photo attached
                        </span>
                      )}
                    </div>
                  </div>

                  {reviewModal.photoUrl && (
                    <div className="pt-2">
                      <img
                        src={reviewModal.photoUrl}
                        alt="Preview"
                        className="w-16 h-16 object-cover rounded-lg border border-neutral-700"
                      />
                    </div>
                  )}
                </div>

                <button
                  type="submit"
                  className="w-full py-2.5 bg-amber-400 text-black font-mono text-xs uppercase tracking-wider rounded-lg font-medium"
                >
                  Publish Verified Review
                </button>
              </form>
            </div>
          </div>
        )}

        {/* ADDRESS SUB-MODAL */}
        {addressModal.open && (
          <div className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/80">
            <div className="w-full max-w-lg bg-neutral-900 border border-neutral-800 rounded-2xl p-6 space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="font-serif text-base text-white">
                  {addressModal.id ? 'Edit Destination' : 'New Delivery Address'}
                </h3>
                <button
                  onClick={() => setAddressModal({ ...addressModal, open: false })}
                  className="text-neutral-400 hover:text-white"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <form onSubmit={handleSaveAddress} className="space-y-3">
                <div className="grid grid-cols-2 gap-3">
                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase text-neutral-400">
                      Recipient Name
                    </label>
                    <input
                      type="text"
                      required
                      value={addressModal.fullName}
                      onChange={e => setAddressModal({ ...addressModal, fullName: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                    />
                  </div>
                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase text-neutral-400">
                      Contact Number
                    </label>
                    <input
                      type="tel"
                      required
                      value={addressModal.phone}
                      onChange={e => setAddressModal({ ...addressModal, phone: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                    />
                  </div>
                </div>

                <div className="space-y-1">
                  <label className="text-[10px] font-mono uppercase text-neutral-400">
                    Street Address
                  </label>
                  <input
                    type="text"
                    required
                    value={addressModal.streetAddress}
                    onChange={e =>
                      setAddressModal({ ...addressModal, streetAddress: e.target.value })
                    }
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                  />
                </div>

                <div className="grid grid-cols-3 gap-3">
                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase text-neutral-400">City</label>
                    <input
                      type="text"
                      required
                      value={addressModal.city}
                      onChange={e => setAddressModal({ ...addressModal, city: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                    />
                  </div>
                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase text-neutral-400">
                      State
                    </label>
                    <input
                      type="text"
                      required
                      value={addressModal.state}
                      onChange={e => setAddressModal({ ...addressModal, state: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                    />
                  </div>
                  <div className="space-y-1">
                    <label className="text-[10px] font-mono uppercase text-neutral-400">
                      PIN Code
                    </label>
                    <input
                      type="text"
                      required
                      value={addressModal.postalCode}
                      onChange={e =>
                        setAddressModal({ ...addressModal, postalCode: e.target.value })
                      }
                      className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-sm text-white"
                    />
                  </div>
                </div>

                <label className="flex items-center gap-2 cursor-pointer pt-2">
                  <input
                    type="checkbox"
                    checked={addressModal.isDefault}
                    onChange={e =>
                      setAddressModal({ ...addressModal, isDefault: e.target.checked })
                    }
                    className="rounded bg-neutral-950 border-neutral-800 text-white"
                  />
                  <span className="text-xs text-neutral-300 font-mono">
                    Set as primary delivery address
                  </span>
                </label>

                <button
                  type="submit"
                  className="w-full mt-2 py-2.5 bg-white text-black font-mono text-xs uppercase tracking-wider rounded-lg font-medium"
                >
                  Save Address
                </button>
              </form>
            </div>
          </div>
        )}
      </div>
    </AnimatePresence>
  )
}
