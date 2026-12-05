import React from 'react'
import { CheckCircle2, ArrowRight, FileDown } from 'lucide-react'
import { API_BASE } from '../lib/api'

export default function OrderSuccessModal({ order, onClose }) {
  if (!order) return null

  const orderId = order.id || order.orderId
  const invoiceUrl = `${API_BASE}/api/orders/${orderId}/invoice`

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Order Confirmation"
      className="fixed inset-0 z-50 overflow-y-auto bg-black/85 backdrop-blur-md flex items-center justify-center p-4 animate-in fade-in duration-200"
    >
      <div className="bg-[#0b0b0e] rounded-3xl max-w-md w-full p-6 sm:p-8 text-center shadow-2xl relative border border-neutral-800 text-neutral-100">
        {/* Animated Badge */}
        <div className="w-16 h-16 bg-neutral-900 border border-neutral-700 text-white rounded-full flex items-center justify-center mx-auto mb-4 animate-pulse">
          <CheckCircle2 className="w-8 h-8" />
        </div>

        <span className="px-3 py-1 bg-neutral-900 border border-neutral-800 text-neutral-300 text-[10px] font-mono tracking-widest uppercase rounded-full">
          Fulfillment Stage: {order.status || 'PLACED'}
        </span>

        <h2 className="font-serif text-2xl font-bold text-white mt-3 mb-2">
          Order Confirmed &amp; Secured
        </h2>

        <p className="text-xs font-mono text-neutral-400 mb-6">
          Your reservation <strong>#{orderId}</strong> has been committed to our system. Our atelier
          concierge will prepare your garment dispatch.
        </p>

        {/* Order Details Snapshot Card */}
        <div className="bg-[#060608] rounded-2xl p-4 text-left text-xs font-mono text-neutral-300 space-y-2 mb-6 border border-neutral-900">
          {order.customerName && (
            <div className="flex justify-between">
              <span className="text-neutral-500">Patron:</span>
              <span className="font-bold text-white">{order.customerName}</span>
            </div>
          )}
          {order.deliveryAddress && (
            <div className="flex justify-between">
              <span className="text-neutral-500">Dispatch Address:</span>
              <span className="font-semibold text-neutral-300 text-right max-w-[200px] truncate">
                {order.deliveryAddress}
              </span>
            </div>
          )}
          {order.totalAmount != null && (
            <div className="flex justify-between border-t border-neutral-800 pt-2 font-bold text-sm text-white">
              <span>Total Amount:</span>
              <span>₹{Number(order.totalAmount).toLocaleString('en-IN')}</span>
            </div>
          )}
        </div>

        <div className="space-y-2.5">
          {orderId && (
            <a
              href={invoiceUrl}
              target="_blank"
              rel="noreferrer"
              className="w-full py-3 px-6 border border-neutral-700 text-neutral-200 rounded-full font-mono text-xs uppercase tracking-widest hover:border-white hover:text-white transition-colors flex items-center justify-center gap-2"
            >
              <FileDown className="w-4 h-4" /> Download GST Invoice (PDF)
            </a>
          )}
          <button
            onClick={onClose}
            className="w-full py-3.5 px-6 bg-white text-black rounded-full font-mono text-xs uppercase tracking-widest font-bold hover:bg-neutral-200 transition-colors flex items-center justify-center gap-2"
          >
            Return to Runway <ArrowRight className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  )
}
