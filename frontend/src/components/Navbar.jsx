import React from 'react'
import { ShoppingBag, Heart, Search, ShieldCheck, Sparkles, User, Truck, Store } from 'lucide-react'

export default function Navbar({
  categories = [],
  selectedCategory,
  onSelectCategory,
  searchTerm,
  onSearchChange,
  cartCount,
  onOpenCart,
  wishlistCount,
  onOpenWishlist,
  onOpenAdmin,
  onOpenSeller,
  user,
  onOpenAuth,
  onOpenDashboard,
  onOpenTracking,
}) {
  return (
    <header className="sticky top-0 z-40 bg-[#060608]/90 backdrop-blur-xl border-b border-neutral-900 transition-all duration-300">
      {/* Top Luxury Banner */}
      <div className="bg-[#0b0b0e] border-b border-neutral-900/60 text-neutral-400 text-[10px] tracking-[0.25em] uppercase py-2 px-4 text-center font-mono flex items-center justify-center gap-3">
        <span className="w-1.5 h-1.5 rounded-full bg-neutral-400 animate-ping" />
        <span>PARIS • TOKYO • NEW YORK • COMPLIMENTARY COURIER OVER ₹1,499</span>
        <span className="w-1.5 h-1.5 rounded-full bg-neutral-400" />
      </div>

      {/* Main Header Bar */}
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-20">
          {/* Brand Identity */}
          <div
            className="flex-shrink-0 cursor-pointer text-left"
            onClick={() => onSelectCategory('all')}
          >
            <span className="font-display text-2xl sm:text-3xl tracking-[0.2em] font-extrabold silver-shimmer">
              REGENT
            </span>
            <p className="font-mono text-[9px] tracking-[0.35em] text-neutral-400 uppercase -mt-0.5">
              HAUTE COUTURE • STYLESTORE
            </p>
          </div>

          {/* Desktop Navigation Links */}
          <nav className="hidden md:flex items-center space-x-6 lg:space-x-8">
            <button
              onClick={() => onSelectCategory('all')}
              className={`text-xs font-mono tracking-[0.2em] uppercase transition-colors py-2 ${
                selectedCategory === 'all'
                  ? 'text-white border-b border-white font-bold'
                  : 'text-neutral-400 hover:text-white'
              }`}
            >
              All Runway
            </button>

            {categories.map(cat => (
              <button
                key={cat.id}
                onClick={() => onSelectCategory(String(cat.id))}
                className={`text-xs font-mono tracking-[0.2em] uppercase transition-colors py-2 ${
                  selectedCategory === String(cat.id)
                    ? 'text-white border-b border-white font-bold'
                    : 'text-neutral-400 hover:text-white'
                }`}
              >
                {cat.name}
              </button>
            ))}
          </nav>

          {/* Right Action Icons */}
          <div className="flex items-center space-x-3 sm:space-x-4">
            {/* Search Input Bar */}
            <div className="relative hidden sm:block w-44 lg:w-56">
              <input
                type="text"
                placeholder="Search archive..."
                value={searchTerm}
                onChange={e => onSearchChange(e.target.value)}
                className="w-full pl-8 pr-3 py-1.5 text-xs font-mono bg-neutral-900/80 border border-neutral-800 rounded-full focus:outline-none focus:border-neutral-500 transition-all placeholder:text-neutral-600 text-neutral-200"
              />
              <Search className="w-3.5 h-3.5 text-neutral-500 absolute left-3 top-2.5" />
            </div>

            {/* Wishlist Button */}
            <button
              onClick={onOpenWishlist}
              className="relative p-2 text-neutral-400 hover:text-white transition-colors rounded-full hover:bg-neutral-900"
              title="Saved Archive"
            >
              <Heart className="w-4 h-4" />
              {wishlistCount > 0 && (
                <span className="absolute 0 top-0.5 right-0.5 bg-neutral-200 text-neutral-950 text-[9px] font-mono font-bold w-3.5 h-3.5 rounded-full flex items-center justify-center">
                  {wishlistCount}
                </span>
              )}
            </button>

            {/* Shopping Bag Button */}
            <button
              onClick={onOpenCart}
              className="relative p-2 text-neutral-400 hover:text-white transition-colors rounded-full hover:bg-neutral-900"
              title="Shopping Bag"
            >
              <ShoppingBag className="w-4 h-4" />
              {cartCount > 0 && (
                <span className="absolute 0 top-0.5 right-0.5 bg-white text-black text-[9px] font-mono font-bold w-3.5 h-3.5 rounded-full flex items-center justify-center animate-pulse">
                  {cartCount}
                </span>
              )}
            </button>

            {/* Track Order Button */}
            <button
              onClick={() => onOpenTracking && onOpenTracking()}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-full border border-neutral-800 bg-neutral-900/60 hover:bg-neutral-800 text-[11px] font-mono uppercase tracking-wider text-neutral-300 hover:text-white transition-colors"
              title="Track Shipment"
            >
              <Truck className="w-3.5 h-3.5 text-neutral-400" />
              <span className="hidden sm:inline">Track</span>
            </button>

            {/* Customer Account Button */}
            <button
              onClick={() => (user ? onOpenDashboard() : onOpenAuth())}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-full border border-neutral-800 bg-neutral-900/60 hover:bg-neutral-800 text-[11px] font-mono uppercase tracking-wider text-neutral-200 hover:text-white transition-colors"
            >
              <User className="w-3.5 h-3.5 text-neutral-400" />
              <span>{user ? user.name.split(' ')[0] : 'Sign In'}</span>
            </button>

            {/* Seller / Merchant Portal Button */}
            <button
              onClick={onOpenSeller}
              className="hidden lg:flex items-center gap-1.5 px-3 py-1 rounded-full border border-purple-900/60 bg-purple-950/40 hover:bg-purple-900/60 text-[10px] font-mono tracking-widest uppercase text-purple-300 hover:text-white transition-colors"
              title="Seller & Merchant Portal"
            >
              <Store className="w-3 h-3 text-purple-400" />
              Seller Studio
            </button>
          </div>
        </div>

        {/* Mobile Search & Categories */}
        <div className="md:hidden pb-3 pt-1 border-t border-neutral-900 flex flex-col gap-2">
          <div className="relative w-full">
            <input
              type="text"
              placeholder="Search archive..."
              value={searchTerm}
              onChange={e => onSearchChange(e.target.value)}
              className="w-full pl-8 pr-3 py-1.5 text-xs font-mono bg-neutral-900 border border-neutral-800 rounded-lg text-neutral-200"
            />
            <Search className="w-3.5 h-3.5 text-neutral-500 absolute left-2.5 top-2.5" />
          </div>

          <div className="flex overflow-x-auto space-x-2 no-scrollbar py-1">
            <button
              onClick={() => onSelectCategory('all')}
              className={`whitespace-nowrap px-3 py-1 rounded-full text-[11px] font-mono uppercase ${
                selectedCategory === 'all'
                  ? 'bg-white text-black font-bold'
                  : 'bg-neutral-900 text-neutral-400'
              }`}
            >
              All
            </button>
            {categories.map(cat => (
              <button
                key={cat.id}
                onClick={() => onSelectCategory(String(cat.id))}
                className={`whitespace-nowrap px-3 py-1 rounded-full text-[11px] font-mono uppercase ${
                  selectedCategory === String(cat.id)
                    ? 'bg-white text-black font-bold'
                    : 'bg-neutral-900 text-neutral-400'
                }`}
              >
                {cat.name}
              </button>
            ))}
            <button
              onClick={onOpenTracking}
              className="whitespace-nowrap px-3 py-1 rounded-full text-[11px] font-mono uppercase bg-neutral-900 text-neutral-300 border border-neutral-800"
            >
              Track
            </button>
          </div>
        </div>
      </div>
    </header>
  )
}
