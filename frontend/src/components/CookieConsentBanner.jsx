import React, { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import { ShieldCheck } from 'lucide-react'

const STORAGE_KEY = 'stylestore_cookie_consent'

export default function CookieConsentBanner() {
  const [visible, setVisible] = useState(false)
  const [analytics, setAnalytics] = useState(true)

  useEffect(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY)
      if (!saved) setVisible(true)
    } catch {
      // ignore storage errors
    }
  }, [])

  if (!visible) return null

  const savePreference = acceptAll => {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          essential: true,
          analytics: acceptAll ? true : analytics,
          updatedAt: new Date().toISOString(),
        })
      )
    } catch {
      // ignore
    }
    setVisible(false)
  }

  return (
    <aside
      aria-label="Cookie and Privacy Consent"
      className="fixed bottom-4 left-4 right-4 md:left-6 md:right-auto md:max-w-md z-40 rounded-2xl border border-[#1e3a5f] bg-[#111827]/95 backdrop-blur-md p-5 shadow-2xl text-[#f5f0e8]"
    >
      <div className="flex items-start gap-3">
        <ShieldCheck className="w-5 h-5 text-[#c8b88a] shrink-0 mt-0.5" aria-hidden="true" />
        <div className="space-y-3 text-xs">
          <p className="font-semibold text-sm text-[#f5f0e8]">Privacy &amp; Cookie Preferences</p>
          <p className="text-[#94a3b8] leading-relaxed">
            StyleStore uses strictly necessary HttpOnly session cookies for authentication and cart
            security. Under India&apos;s DPDP Act, you control optional analytics cookies.{' '}
            <Link to="/privacy" className="text-[#c8b88a] underline hover:text-[#f5f0e8]">
              Privacy Policy
            </Link>
          </p>
          <label className="flex items-center gap-2 text-[#cbd5e1] cursor-pointer">
            <input
              type="checkbox"
              checked={analytics}
              onChange={e => setAnalytics(e.target.checked)}
              className="rounded border-[#1e3a5f] bg-[#0a0f1e]"
            />
            <span>Allow performance &amp; analytics cookies</span>
          </label>
          <div className="flex flex-wrap gap-2 pt-1">
            <button
              type="button"
              onClick={() => savePreference(true)}
              className="px-4 py-2 rounded-xl bg-[#f5f0e8] text-[#0a0f1e] font-semibold hover:bg-[#e8e0d0] transition-colors"
            >
              Accept All
            </button>
            <button
              type="button"
              onClick={() => savePreference(false)}
              className="px-4 py-2 rounded-xl border border-[#1e3a5f] text-[#f5f0e8] hover:border-[#c8b88a] transition-colors"
            >
              Save Preferences
            </button>
          </div>
        </div>
      </div>
    </aside>
  )
}
