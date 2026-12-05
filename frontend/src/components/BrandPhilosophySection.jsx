import React from 'react'
import { Feather, ShieldCheck, Leaf, Compass } from 'lucide-react'

export default function BrandPhilosophySection() {
  const pillars = [
    {
      icon: Feather,
      title: 'Uncompromised Organic Fibers',
      desc: 'Sourced directly from Giza cotton fields and Tasmanian high-country pastures. Zero synthetic microfibers touch our looms.',
    },
    {
      icon: Compass,
      title: 'Numbered Atelier Editions',
      desc: 'Each production run is strictly limited to 250 pieces worldwide, hand-stamped with unique archive serial credentials.',
    },
    {
      icon: Leaf,
      title: 'Carbon-Neutral Courier',
      desc: 'Every garment is packaged in 100% biodegradable matte pulp cases and dispatched via certified offset air logistics.',
    },
    {
      icon: ShieldCheck,
      title: 'Lifetime Stitch Guarantee',
      desc: 'Our confidence in bespoke craftsmanship is absolute. Complimentary repair and restoration for the lifetime of the piece.',
    },
  ]

  return (
    <section className="bg-[#050507] py-24 sm:py-32 border-b border-neutral-900 text-neutral-100 relative overflow-hidden">
      {/* Background radial spotlight */}
      <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[700px] h-[700px] bg-white/[0.02] blur-3xl rounded-full pointer-events-none" />

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 relative z-10">
        {/* Title */}
        <div className="text-center max-w-2xl mx-auto mb-16 sm:mb-20">
          <span className="font-mono text-xs tracking-[0.3em] uppercase text-neutral-500 block mb-3">
            HERITAGE & CRAFTSMANSHIP
          </span>
          <h2 className="font-serif text-3xl sm:text-4xl font-bold tracking-tight text-white leading-tight">
            The Pillars of{' '}
            <span className="italic font-light text-neutral-400">Regent Couture</span>
          </h2>
          <p className="mt-4 text-xs sm:text-sm text-neutral-400 font-light leading-relaxed">
            In an era of disposable fashion, we build timeless monuments. Garments engineered to
            endure, patina gracefully, and outlive fleeting seasonal trends.
          </p>
        </div>

        {/* 4 Pillars Grid */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
          {pillars.map((item, idx) => {
            const Icon = item.icon
            return (
              <div
                key={idx}
                className="p-6 rounded-2xl bg-neutral-950/60 border border-neutral-900/80 hover:border-neutral-700 hover:bg-neutral-900/40 transition-all duration-300 group"
              >
                <div className="w-10 h-10 rounded-xl bg-neutral-900 border border-neutral-800 flex items-center justify-center text-white mb-5 group-hover:scale-110 transition-transform">
                  <Icon className="w-5 h-5 text-neutral-300" />
                </div>
                <h3 className="font-serif text-lg font-bold text-white mb-2">{item.title}</h3>
                <p className="text-xs text-neutral-400 font-light leading-relaxed">{item.desc}</p>
              </div>
            )
          })}
        </div>
      </div>
    </section>
  )
}
