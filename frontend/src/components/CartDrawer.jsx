// src/components/CartDrawer.jsx
import React from 'react'
import { X, Trash2, ArrowRight, ShoppingBag, Truck, AlertTriangle } from 'lucide-react'
import { useCart } from '../context/CartContext'

export default function CartDrawer({ isOpen, onClose, onProceedToCheckout }) {
  const { items, itemCount, subtotal, hasIssues, notices, updateQuantity, remove, dismissNotice } =
    useCart()

  if (!isOpen) return null

  const freeShippingThreshold = 1499
  const progressPercent = Math.min(100, Math.round((subtotal / freeShippingThreshold) * 100))
  const amountNeeded = Math.max(0, freeShippingThreshold - subtotal)

  return (
    <div className="fixed inset-0 z-50 overflow-hidden bg-black/80 backdrop-blur-md animate-in fade-in duration-200">
      <div className="absolute inset-y-0 right-0 max-w-full flex pl-10">
        <div className="w-screen max-w-md bg-[#0b0b0e] shadow-2xl flex flex-col border-l border-neutral-800 animate-in slide-in-from-right duration-300 text-neutral-100">
          {/* Header */}
          <div className="p-5 border-b border-neutral-900 flex items-center justify-between">
            <div className="flex items-center gap-2">
              <ShoppingBag className="w-4 h-4 text-neutral-300" />
              <h2 className="font-serif text-lg font-bold text-white tracking-wide">
                Archive Bag ({itemCount})
              </h2>
            </div>
            <button
              onClick={onClose}
              className="p-1 rounded-full text-neutral-400 hover:text-white hover:bg-neutral-900 transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Courier Progress Bar */}
          <div className="px-5 py-3 bg-[#070709] border-b border-neutral-900 text-xs font-mono">
            <div className="flex items-center justify-between mb-1.5 text-neutral-400">
              <span className="flex items-center gap-1.5 text-[11px]">
                <Truck className="w-3.5 h-3.5 text-neutral-200" />
                {amountNeeded > 0
                  ? `Add ₹${amountNeeded.toLocaleString('en-IN')} for complimentary courier`
                  : 'Complimentary Express Courier Unlocked'}
              </span>
              <span className="font-bold text-white">{progressPercent}%</span>
            </div>
            <div className="w-full bg-neutral-900 h-1 rounded-full overflow-hidden">
              <div
                className="bg-white h-full transition-all duration-500 rounded-full"
                style={{ width: `${progressPercent}%` }}
              />
            </div>
          </div>

          {/* Notices */}
          {notices && notices.length > 0 && (
            <div className="p-3 bg-amber-950/30 border-b border-amber-900/50 space-y-1">
              {notices.map((n, idx) => (
                <div
                  key={idx}
                  className="flex items-center justify-between text-xs text-amber-300 font-mono"
                >
                  <span>{n}</span>
                  <button
                    onClick={() => dismissNotice(idx)}
                    className="text-amber-400 hover:text-white ml-2"
                  >
                    <X className="w-3 h-3" />
                  </button>
                </div>
              ))}
            </div>
          )}

          {/* Cart List */}
          <div className="flex-1 overflow-y-auto p-5 divide-y divide-neutral-900">
            {items.length === 0 ? (
              <div className="h-full flex flex-col items-center justify-center text-center p-6 text-neutral-500">
                <ShoppingBag className="w-12 h-12 stroke-[1] mb-3 text-neutral-700" />
                <p className="font-serif text-lg text-white font-semibold mb-1">
                  Your bag is empty
                </p>
                <p className="text-xs font-mono text-neutral-500 max-w-xs mb-6">
                  Explore our archive of tailored garments engineered with luxury fibers.
                </p>
                <button
                  onClick={onClose}
                  className="px-6 py-2.5 bg-white text-black rounded-full font-mono text-xs uppercase tracking-widest font-bold hover:bg-neutral-200 transition-colors"
                >
                  Explore Collection
                </button>
              </div>
            ) : (
              items.map(item => (
                <div key={item.id} className="py-4 flex gap-4">
                  {item.imageUrl && (
                    <img
                      src={item.imageUrl}
                      alt={item.productName}
                      className="w-16 h-20 object-cover rounded-md bg-neutral-900 border border-neutral-800 shrink-0"
                    />
                  )}
                  <div className="flex-1 min-w-0 flex flex-col justify-between">
                    <div>
                      <h3 className="font-serif text-sm font-medium text-white truncate">
                        {item.productName}
                      </h3>
                      <p className="text-[11px] font-mono text-neutral-400 mt-0.5">
                        {item.size} · {item.colour}
                      </p>
                      {item.issue && (
                        <p className="text-[10px] font-mono text-amber-400 flex items-center gap-1 mt-1">
                          <AlertTriangle className="w-3 h-3" />
                          {item.issue}
                        </p>
                      )}
                    </div>

                    <div className="flex items-center justify-between mt-2">
                      <div className="flex items-center border border-neutral-800 rounded bg-neutral-950">
                        <button
                          onClick={() => updateQuantity(item.id, item.quantity - 1)}
                          className="px-2 py-0.5 text-xs text-neutral-400 hover:text-white"
                        >
                          −
                        </button>
                        <span className="px-2 text-xs font-mono text-white">{item.quantity}</span>
                        <button
                          onClick={() => updateQuantity(item.id, item.quantity + 1)}
                          className="px-2 py-0.5 text-xs text-neutral-400 hover:text-white"
                        >
                          +
                        </button>
                      </div>

                      <div className="flex items-center gap-3">
                        <span className="font-mono text-xs font-semibold text-white">
                          ₹
                          {Number(item.lineTotal || item.unitPrice * item.quantity).toLocaleString(
                            'en-IN'
                          )}
                        </span>
                        <button
                          onClick={() => remove(item.id)}
                          className="text-neutral-500 hover:text-red-400 transition-colors"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Footer Checkout CTA */}
          {items.length > 0 && (
            <div className="p-5 border-t border-neutral-900 bg-[#070709] space-y-4">
              <div className="space-y-1.5 font-mono text-xs">
                <div className="flex justify-between text-neutral-400">
                  <span>Subtotal</span>
                  <span>₹{subtotal.toLocaleString('en-IN')}</span>
                </div>
                <div className="flex justify-between text-neutral-400">
                  <span>Courier Delivery</span>
                  <span>{amountNeeded === 0 ? 'Complimentary' : 'Calculated at checkout'}</span>
                </div>
                <div className="flex justify-between text-white font-bold text-sm pt-2 border-t border-neutral-800">
                  <span>Total</span>
                  <span>₹{subtotal.toLocaleString('en-IN')}</span>
                </div>
              </div>

              {hasIssues && (
                <p className="text-[11px] font-mono text-amber-400 text-center">
                  Please resolve sold-out pieces before proceeding to checkout.
                </p>
              )}

              <button
                disabled={hasIssues}
                onClick={() => {
                  onClose()
                  if (onProceedToCheckout) onProceedToCheckout()
                }}
                className="w-full py-3.5 bg-white text-black font-mono text-xs uppercase tracking-widest font-bold rounded-xl hover:bg-neutral-200 transition-all flex items-center justify-center gap-2 shadow-lg disabled:opacity-50"
              >
                Proceed to Checkout
                <ArrowRight className="w-4 h-4" />
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
