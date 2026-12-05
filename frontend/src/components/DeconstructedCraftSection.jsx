import React, { useState } from 'react'
import { Sparkles, Layers, Scissors, Feather, ShieldCheck } from 'lucide-react'

export default function DeconstructedCraftSection() {
  const [activeTab, setActiveTab] = useState(0)

  const craftDetails = [
    {
      title: 'Whip-Tipped, Artisanal Collar',
      subtitle: 'FRAME 01 • COLLAR ENGINEERING',
      desc: 'Finished with a fine 1.5mm silver contrast whip-stitch. Engineered with internal collar stays to maintain an impeccable standing arch even after hundreds of wears.',
      stat: '1.5mm',
      statLabel: 'Hand-whip tipping',
      image:
        'https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=800&q=80',
    },
    {
      title: 'Seamless Concealed Placket',
      subtitle: 'FRAME 02 • CLOSURE ARCHITECTURE',
      desc: 'Crafted with genuine Australian mother-of-pearl buttons nested beneath an invisible fly-front placket. No external stitching disrupts the pure obsidian geometry.',
      stat: 'Zero',
      statLabel: 'Visible front stitches',
      image:
        'https://images.unsplash.com/photo-1581655353564-df123a1eb820?auto=format&fit=crop&w=800&q=80',
    },
    {
      title: '360 GSM Double-Mercerized Weave',
      subtitle: 'FRAME 03 • FIBER INTEGRITY',
      desc: 'Woven from long-staple Egyptian Giza cotton, double-mercerized under controlled tension. Produces an obsidian sheen that captures and reflects low-key cinematic light.',
      stat: '360 GSM',
      statLabel: 'Heavyweight pique drape',
      image:
        'https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?auto=format&fit=crop&w=800&q=80',
    },
  ]

  return (
    <section className="relative bg-[#070709] py-24 sm:py-32 border-y border-neutral-900 overflow-hidden">
      {/* Background ambient lighting */}
      <div className="absolute top-0 right-0 w-[500px] h-[500px] bg-gradient-to-bl from-white/[0.04] to-transparent blur-3xl pointer-events-none" />
      <div className="absolute bottom-0 left-0 w-[500px] h-[500px] bg-gradient-to-tr from-neutral-800/[0.06] to-transparent blur-3xl pointer-events-none" />

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Editorial Heading */}
        <div className="text-center max-w-3xl mx-auto mb-16 sm:mb-20">
          <span className="font-mono text-xs tracking-[0.3em] uppercase text-neutral-500 block mb-3">
            ARCHITECTURAL APPAREL • DECONSTRUCTED BY DESIGN
          </span>
          <h2 className="font-serif text-3xl sm:text-5xl font-bold tracking-tight text-white leading-tight">
            Born of Darkness. <br />
            <span className="italic font-light text-neutral-400">Tailored From Shadow.</span>
          </h2>
          <p className="mt-4 text-sm sm:text-base text-neutral-400 font-light leading-relaxed">
            Every garment begins with a structural philosophy. We strip away superficial logos to
            reveal the uncompromising geometry of raw luxury materials.
          </p>
        </div>

        {/* 3-Tab Architectural Breakdown */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
          {/* Left Column: Interactive Craft Spec Selectors */}
          <div className="lg:col-span-5 space-y-4">
            {craftDetails.map((item, index) => {
              const isActive = activeTab === index
              return (
                <div
                  key={index}
                  onClick={() => setActiveTab(index)}
                  className={`p-6 rounded-2xl cursor-pointer transition-all duration-300 border ${
                    isActive
                      ? 'bg-neutral-900/90 border-neutral-700 shadow-xl'
                      : 'bg-neutral-950/40 border-neutral-900/80 hover:border-neutral-800 hover:bg-neutral-900/40'
                  }`}
                >
                  <span className="font-mono text-[10px] tracking-widest text-neutral-500 uppercase block mb-1">
                    {item.subtitle}
                  </span>
                  <h3 className="font-serif text-lg font-bold text-white mb-2">{item.title}</h3>
                  <p className="text-xs text-neutral-400 leading-relaxed">{item.desc}</p>

                  <div className="mt-4 flex items-baseline gap-2 pt-3 border-t border-neutral-800/80">
                    <span className="font-mono text-xl font-bold text-white tracking-tight">
                      {item.stat}
                    </span>
                    <span className="text-[11px] font-mono text-neutral-500 uppercase tracking-wider">
                      {item.statLabel}
                    </span>
                  </div>
                </div>
              )
            })}
          </div>

          {/* Right Column: High-Res Macro Visual */}
          <div className="lg:col-span-7 relative aspect-[4/3] rounded-2xl overflow-hidden border border-neutral-800 bg-neutral-950 shadow-2xl group">
            <img
              src={craftDetails[activeTab].image}
              alt={craftDetails[activeTab].title}
              className="w-full h-full object-cover object-center transition-all duration-1000 scale-100 group-hover:scale-105"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />

            {/* Bottom Caption Overlay */}
            <div className="absolute bottom-6 left-6 right-6 flex items-end justify-between">
              <div>
                <span className="px-2.5 py-1 rounded bg-black/70 backdrop-blur-md text-[10px] font-mono uppercase tracking-widest text-neutral-300 border border-neutral-800 mb-2 inline-block">
                  Atelier Inspection #904
                </span>
                <p className="font-serif text-xl font-bold text-white">
                  {craftDetails[activeTab].title}
                </p>
              </div>

              <div className="hidden sm:block text-right">
                <span className="font-mono text-2xl font-bold text-neutral-200">
                  {craftDetails[activeTab].stat}
                </span>
              </div>
            </div>
          </div>
        </div>

        {/* Editorial Quote Banner */}
        <div className="mt-20 p-8 sm:p-12 rounded-3xl bg-neutral-950 border border-neutral-900 text-center relative overflow-hidden">
          <div className="absolute inset-0 smoke-mist pointer-events-none" />
          <p className="font-serif text-xl sm:text-3xl text-neutral-200 italic max-w-3xl mx-auto leading-relaxed relative z-10">
            “Some things are made to disappear into the dark. <br className="hidden sm:block" />
            This one was made to own it.”
          </p>
          <span className="mt-4 inline-block font-mono text-[11px] tracking-[0.25em] uppercase text-neutral-500 relative z-10">
            — REGENT CREATIVE MANIFESTO • PARIS / MILAN
          </span>
        </div>
      </div>
    </section>
  )
}
