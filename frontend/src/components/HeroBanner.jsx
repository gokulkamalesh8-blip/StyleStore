import React from 'react'
import { ArrowRight, ShieldCheck, RefreshCw, Truck, Tag } from 'lucide-react'

export default function HeroBanner({ onExplore }) {
  return (
    <div className="relative bg-neutral-900 text-white overflow-hidden">
      {/* Background Image with Dark Gradient Overlay */}
      <div className="absolute inset-0 z-0">
        <img
          src="https://images.unsplash.com/photo-1490481651871-ab68de25d43d?auto=format&fit=crop&w=1920&q=80"
          alt="StyleStore Haute Couture Season Collection"
          className="w-full h-full object-cover object-center opacity-40 scale-105 transition-transform duration-1000"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-neutral-950 via-neutral-950/70 to-transparent" />
      </div>

      {/* Hero Content */}
      <div className="relative z-10 max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20 sm:py-28 lg:py-36">
        <div className="max-w-2xl">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 backdrop-blur-md border border-white/20 text-xs font-medium uppercase tracking-widest text-amber-300 mb-6">
            <Tag className="w-3.5 h-3.5" />
            Autumn / Winter 2026 Collection
          </div>
          <h1 className="font-serif text-4xl sm:text-5xl lg:text-6xl font-bold tracking-tight text-white leading-tight">
            Elegance in Every <span className="italic font-light text-neutral-300">Thread.</span>
          </h1>
          <p className="mt-5 text-base sm:text-lg text-neutral-300 font-normal leading-relaxed">
            Discover curated designer apparel engineered with breathable organic fabrics, bespoke
            tailoring, and contemporary silhouettes designed for effortless sophistication.
          </p>

          <div className="mt-8 flex flex-wrap gap-4 items-center">
            <button
              onClick={onExplore}
              className="inline-flex items-center gap-3 px-8 py-3.5 bg-white text-neutral-950 text-sm font-semibold tracking-wider uppercase rounded-full hover:bg-neutral-200 transition-all shadow-lg hover:shadow-xl hover:gap-4"
            >
              Shop The Runway
              <ArrowRight className="w-4 h-4" />
            </button>
            <span className="text-xs text-neutral-400 uppercase tracking-widest pl-2">
              Over 200+ Handcrafted Variants
            </span>
          </div>
        </div>
      </div>

      {/* Feature Value Props Ribbon */}
      <div className="relative z-10 border-t border-neutral-800 bg-neutral-950/80 backdrop-blur-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4 text-center md:text-left">
            <div className="flex items-center justify-center md:justify-start gap-3">
              <Truck className="w-5 h-5 text-amber-400 flex-shrink-0" />
              <div>
                <p className="text-xs font-semibold text-white">Free Express Shipping</p>
                <p className="text-[11px] text-neutral-400">On all orders above ₹1,499</p>
              </div>
            </div>
            <div className="flex items-center justify-center md:justify-start gap-3">
              <RefreshCw className="w-5 h-5 text-amber-400 flex-shrink-0" />
              <div>
                <p className="text-xs font-semibold text-white">7-Day Easy Returns</p>
                <p className="text-[11px] text-neutral-400">Hassle-free doorstep pickup</p>
              </div>
            </div>
            <div className="flex items-center justify-center md:justify-start gap-3">
              <ShieldCheck className="w-5 h-5 text-amber-400 flex-shrink-0" />
              <div>
                <p className="text-xs font-semibold text-white">100% Authentic Quality</p>
                <p className="text-[11px] text-neutral-400">Handpicked organic materials</p>
              </div>
            </div>
            <div className="flex items-center justify-center md:justify-start gap-3">
              <Tag className="w-5 h-5 text-amber-400 flex-shrink-0" />
              <div>
                <p className="text-xs font-semibold text-white">Flexible Payments</p>
                <p className="text-[11px] text-neutral-400">Razorpay UPI, Cards & COD</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
