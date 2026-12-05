import React from 'react'
import { X, Heart, ShoppingBag, Trash2 } from 'lucide-react'

export default function WishlistDrawer({
  isOpen,
  onClose,
  wishlist,
  onRemoveWishlist,
  onSelectProduct,
}) {
  if (!isOpen) return null

  return (
    <div className="fixed inset-0 z-50 overflow-hidden bg-black/80 backdrop-blur-md animate-in fade-in duration-200">
      <div className="absolute inset-y-0 right-0 max-w-full flex pl-10">
        <div className="w-screen max-w-md bg-[#0b0b0e] shadow-2xl flex flex-col border-l border-neutral-800 animate-in slide-in-from-right duration-300 text-neutral-100">
          {/* Header */}
          <div className="p-5 border-b border-neutral-900 flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Heart className="w-4 h-4 text-white fill-white" />
              <h2 className="font-serif text-lg font-bold text-white tracking-wide">
                Saved Archive ({wishlist.length})
              </h2>
            </div>
            <button
              onClick={onClose}
              className="p-1 rounded-full text-neutral-400 hover:text-white hover:bg-neutral-900 transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* List */}
          <div className="flex-1 overflow-y-auto p-5 divide-y divide-neutral-900">
            {wishlist.length === 0 ? (
              <div className="h-full flex flex-col items-center justify-center text-center p-6 text-neutral-500">
                <Heart className="w-12 h-12 stroke-[1] mb-3 text-neutral-700" />
                <p className="font-serif text-lg text-white font-semibold mb-1">
                  Your archive is empty
                </p>
                <p className="text-xs font-mono text-neutral-500 max-w-xs mb-5">
                  Save pieces to monitor availability and reserve prior to seasonal close.
                </p>
              </div>
            ) : (
              wishlist.map(item => (
                <div key={item.id} className="py-4 flex gap-4">
                  <img
                    src={item.imageUrl}
                    alt={item.name}
                    className="w-20 h-24 object-cover object-center rounded-xl bg-neutral-900 border border-neutral-800 flex-shrink-0 cursor-pointer"
                    onClick={() => {
                      onSelectProduct(item)
                      onClose()
                    }}
                  />
                  <div className="flex-1 flex flex-col justify-between">
                    <div>
                      <div className="flex justify-between items-start">
                        <h4
                          onClick={() => {
                            onSelectProduct(item)
                            onClose()
                          }}
                          className="font-serif text-sm font-semibold text-white cursor-pointer line-clamp-1"
                        >
                          {item.name}
                        </h4>
                        <button
                          onClick={() => onRemoveWishlist(item.id)}
                          className="text-neutral-500 hover:text-rose-400 transition-colors p-0.5"
                          title="Remove from archive"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                      <p className="text-[11px] font-mono text-neutral-500 mt-0.5 uppercase tracking-wider">
                        {item.categoryName}
                      </p>
                    </div>

                    <div className="flex items-center justify-between mt-3">
                      <span className="font-mono text-sm font-bold text-white">
                        ₹{Number(item.price).toLocaleString('en-IN')}
                      </span>
                      <button
                        onClick={() => {
                          onSelectProduct(item)
                          onClose()
                        }}
                        className="px-3 py-1.5 bg-neutral-900 hover:bg-white hover:text-black border border-neutral-800 text-neutral-200 rounded-lg text-[10px] font-mono tracking-widest uppercase transition-colors flex items-center gap-1"
                      >
                        <ShoppingBag className="w-3 h-3" /> Select Size
                      </button>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
