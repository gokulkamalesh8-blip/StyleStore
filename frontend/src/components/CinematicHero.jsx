import React, { useState } from 'react'
import { ArrowRight, ShieldCheck, Sparkles, Eye, Ruler } from 'lucide-react'

export default function CinematicHero({ onExplore, onSelectFlagship }) {
  const [activeColor, setActiveColor] = useState('obsidian')

  return (
    <section className="relative min-h-[92vh] flex items-center justify-center bg-[#060608] overflow-hidden pt-12 pb-20 select-none">
      {/* Cinematic Spotlight & Ambient Fog Glow */}
      <div className="absolute inset-0 pointer-events-none">
        {/* Central Spotlight behind garment */}
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[650px] h-[650px] rounded-full bg-gradient-to-b from-white/[0.08] via-neutral-400/[0.03] to-transparent blur-3xl" />
        {/* Atmospheric smoke rings */}
        <div className="absolute top-1/3 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[850px] h-[500px] bg-indigo-500/[0.03] blur-[120px] rounded-full" />
        {/* Radial vignette */}
        <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,transparent_0%,#060608_75%)]" />
      </div>

      <div className="relative z-10 max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 w-full flex flex-col items-center text-center">
        {/* Subtle Brand Pill */}
        <div className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full border border-neutral-800 bg-neutral-900/60 backdrop-blur-md text-[10px] sm:text-xs font-mono tracking-[0.25em] uppercase text-neutral-400 mb-6 animate-pulse">
          <Sparkles className="w-3.5 h-3.5 text-neutral-300" />
          <span>EST. 1994 • REGENT ARCHIVE COLLECTION</span>
        </div>

        {/* Cinematic Main Title */}
        <h1 className="font-serif text-4xl sm:text-6xl lg:text-7xl font-bold tracking-tight text-white mb-3 leading-none">
          The Obsidian <span className="italic font-light text-neutral-400">Polo.</span>
        </h1>

        <p className="font-mono text-xs sm:text-sm tracking-[0.3em] uppercase text-neutral-400 mb-8 font-light">
          TAILORED FROM SHADOW • 360GSM MERCERIZED COTTON
        </p>

        {/* Central Floating Garment Display */}
        <div className="relative w-full max-w-md aspect-[4/5] sm:aspect-square flex items-center justify-center my-2 group">
          {/* Backlight halo behind garment */}
          <div className="absolute inset-8 rounded-full bg-gradient-to-tr from-white/10 via-neutral-300/5 to-transparent blur-2xl group-hover:scale-110 transition-transform duration-1000" />

          {/* Garment Image */}
          <img
            src={
              activeColor === 'obsidian'
                ? 'https://images.unsplash.com/photo-1581655353564-df123a1eb820?auto=format&fit=crop&w=900&q=80'
                : 'https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=900&q=80'
            }
            alt="The Obsidian Polo"
            className="relative z-10 w-full h-full object-contain filter drop-shadow-[0_25px_35px_rgba(0,0,0,0.9)] animate-float transition-all duration-700"
          />

          {/* Floating Tag Overlay */}
          <div className="absolute bottom-4 left-4 z-20 px-3 py-1.5 rounded-lg bg-black/70 backdrop-blur-md border border-neutral-800 text-[11px] text-neutral-300 font-mono text-left hidden sm:block">
            <span className="text-neutral-500 block text-[9px] uppercase tracking-widest">
              Placket & Collar
            </span>
            Silver Tipped Artisanal Knit
          </div>

          <div className="absolute bottom-4 right-4 z-20 px-3 py-1.5 rounded-lg bg-black/70 backdrop-blur-md border border-neutral-800 text-[11px] text-neutral-300 font-mono text-right hidden sm:block">
            <span className="text-neutral-500 block text-[9px] uppercase tracking-widest">
              Weight & Weave
            </span>
            360 GSM Heavy Pique
          </div>
        </div>

        {/* Color Palette Switcher on Hero */}
        <div className="flex items-center gap-4 mt-2 mb-6">
          <span className="text-[11px] font-mono tracking-widest uppercase text-neutral-500">
            Finish:
          </span>
          <div className="flex items-center gap-2 p-1 rounded-full bg-neutral-900/80 border border-neutral-800 backdrop-blur-sm">
            <button
              onClick={() => setActiveColor('obsidian')}
              className={`flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-mono transition-all ${
                activeColor === 'obsidian'
                  ? 'bg-neutral-800 text-white border border-neutral-600 shadow-sm'
                  : 'text-neutral-400 hover:text-white'
              }`}
            >
              <span className="w-2.5 h-2.5 rounded-full bg-neutral-950 border border-neutral-600" />
              Obsidian Noir
            </button>
            <button
              onClick={() => setActiveColor('silver')}
              className={`flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-mono transition-all ${
                activeColor === 'silver'
                  ? 'bg-neutral-800 text-white border border-neutral-600 shadow-sm'
                  : 'text-neutral-400 hover:text-white'
              }`}
            >
              <span className="w-2.5 h-2.5 rounded-full bg-neutral-200 border border-neutral-400" />
              Silver Mist
            </button>
          </div>
        </div>

        {/* Pricing & CTA Controls */}
        <div className="flex flex-col sm:flex-row items-center gap-4 mt-2">
          <button
            onClick={onSelectFlagship}
            className="w-full sm:w-auto px-9 py-3.5 bg-white text-neutral-950 font-serif font-bold text-sm tracking-wider uppercase rounded-full hover:bg-neutral-200 transition-all shadow-[0_0_30px_rgba(255,255,255,0.15)] hover:shadow-[0_0_40px_rgba(255,255,255,0.25)] flex items-center justify-center gap-2 group"
          >
            Reserve The Obsidian — ₹3,899
            <ArrowRight className="w-4 h-4 group-hover:translate-x-1 transition-transform" />
          </button>

          <button
            onClick={onExplore}
            className="w-full sm:w-auto px-7 py-3.5 bg-neutral-900/80 hover:bg-neutral-800 border border-neutral-800 text-neutral-300 hover:text-white font-mono text-xs tracking-[0.2em] uppercase rounded-full transition-all backdrop-blur-md"
          >
            View Runway Collection
          </button>
        </div>

        {/* Micro-statement */}
        <p className="mt-8 text-xs font-serif italic text-neutral-500 max-w-lg">
          "Some things are made to disappear into the dark. This one was made to own it."
        </p>
      </div>
    </section>
  )
}
