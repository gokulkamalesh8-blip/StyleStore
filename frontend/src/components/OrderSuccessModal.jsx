import { useState } from 'react'
import { CheckCircle2, ArrowRight, FileDown } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { downloadOrderInvoice } from '../lib/guestOrderToken'

export default function OrderSuccessModal({ order, onClose }) {
  const { user } = useAuth()
  const [invoiceError, setInvoiceError] = useState(null)
  const [downloadingInvoice, setDownloadingInvoice] = useState(false)

  if (!order) return null

  const orderId = order.id || order.orderId

  const handleDownloadInvoice = async () => {
    if (!orderId || downloadingInvoice) return
    setInvoiceError(null)
    setDownloadingInvoice(true)
    try {
      await downloadOrderInvoice(orderId, { isAuthenticated: Boolean(user) })
    } catch (err) {
      if (err?.status === 401 || err?.status === 403) {
        setInvoiceError(
          'Invoice access denied. Please sign in or use the original checkout session.'
        )
      } else {
        setInvoiceError(err?.message || 'Unable to download invoice. Please try again.')
      }
    } finally {
      setDownloadingInvoice(false)
    }
  }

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
            <button
              type="button"
              onClick={handleDownloadInvoice}
              disabled={downloadingInvoice}
              className="w-full py-3 px-6 border border-neutral-700 text-neutral-200 rounded-full font-mono text-xs uppercase tracking-widest hover:border-white hover:text-white transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
            >
              <FileDown className="w-4 h-4" />
              {downloadingInvoice ? 'Downloading Invoice...' : 'Download GST Invoice (PDF)'}
            </button>
          )}
          {invoiceError && (
            <p className="text-xs font-mono text-red-400 text-center px-2">{invoiceError}</p>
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
