import React, { useState } from 'react'
import { Sparkles, ArrowRight, CheckCircle2 } from 'lucide-react'

export default function NewsletterSection() {
  const [email, setEmail] = useState('')
  const [subscribed, setSubscribed] = useState(false)

  const handleSubmit = e => {
    e.preventDefault()
    if (!email || !email.includes('@')) return
    setSubscribed(true)
  }

  return (
    <section className="bg-[#070709] py-20 border-b border-neutral-900 text-neutral-100 relative overflow-hidden">
      {/* Background ambiance */}
      <div className="absolute inset-0 smoke-mist pointer-events-none" />

      <div className="max-w-3xl mx-auto px-4 text-center relative z-10">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-neutral-900/80 border border-neutral-800 text-[10px] font-mono tracking-[0.25em] uppercase text-neutral-400 mb-4">
          <Sparkles className="w-3 h-3 text-neutral-300" />
          <span>CONFIDENTIAL ACCESS</span>
        </div>

        <h2 className="font-serif text-3xl sm:text-4xl font-bold text-white mb-3">
          Join The Private Obsidian Club
        </h2>

        <p className="text-xs sm:text-sm text-neutral-400 max-w-md mx-auto mb-8 font-light leading-relaxed">
          Receive confidential runway dispatches, private atelier invitations, and secret 24-hour
          access prior to public capsule releases.
        </p>

        {subscribed ? (
          <div className="p-4 rounded-2xl bg-neutral-900 border border-neutral-800 inline-flex items-center gap-2 text-xs font-mono text-emerald-300 animate-in fade-in duration-300">
            <CheckCircle2 className="w-4 h-4 text-emerald-400" />
            <span>Welcome to the Regent Archive. Your private invitation has been recorded.</span>
          </div>
        ) : (
          <form
            onSubmit={handleSubmit}
            className="flex flex-col sm:flex-row items-center gap-3 max-w-md mx-auto"
          >
            <input
              type="email"
              required
              placeholder="Enter your confidential email..."
              value={email}
              onChange={e => setEmail(e.target.value)}
              className="w-full px-5 py-3 rounded-full bg-neutral-900/90 border border-neutral-800 text-xs font-mono text-white placeholder:text-neutral-600 focus:outline-none focus:border-neutral-500 transition-colors"
            />
            <button
              type="submit"
              className="w-full sm:w-auto px-7 py-3 rounded-full bg-white text-black font-mono text-xs uppercase tracking-widest font-bold hover:bg-neutral-200 transition-all shadow-[0_0_20px_rgba(255,255,255,0.15)] flex items-center justify-center gap-2 flex-shrink-0"
            >
              Request Access <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </form>
        )}

        <p className="mt-4 text-[10px] font-mono text-neutral-600 uppercase tracking-widest">
          Zero marketing spam • Strict privacy protocol
        </p>
      </div>
    </section>
  )
}
