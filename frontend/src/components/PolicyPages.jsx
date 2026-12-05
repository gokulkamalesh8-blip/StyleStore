import React from 'react'
import { Link } from 'react-router-dom'
import { ChevronRight, Home } from 'lucide-react'

function Breadcrumbs({ current }) {
  return (
    <nav
      aria-label="Breadcrumb"
      className="flex items-center gap-2 text-xs font-mono text-[#94a3b8] mb-8"
    >
      <Link
        to="/"
        className="inline-flex items-center gap-1 hover:text-[#f5f0e8] transition-colors"
      >
        <Home className="w-3.5 h-3.5" aria-hidden="true" />
        Home
      </Link>
      <ChevronRight className="w-3.5 h-3.5" aria-hidden="true" />
      <span className="text-[#f5f0e8]" aria-current="page">
        {current}
      </span>
    </nav>
  )
}

function PolicyShell({ title, subtitle, children }) {
  return (
    <main className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] px-4 sm:px-8 py-12">
      <div className="max-w-3xl mx-auto">
        <Breadcrumbs current={title} />
        <p className="text-xs font-mono uppercase tracking-[0.25em] text-[#c8b88a] mb-2">
          StyleStore Atelier · Legal &amp; Client Care
        </p>
        <h1 className="text-3xl sm:text-4xl font-semibold text-[#f5f0e8] mb-3">{title}</h1>
        {subtitle && <p className="text-sm text-[#94a3b8] mb-8">{subtitle}</p>}
        <div className="space-y-6 text-sm leading-relaxed text-[#cbd5e1] border-t border-[#1e3a5f] pt-8">
          {children}
        </div>
        <div className="mt-12 pt-6 border-t border-[#1e3a5f]">
          <Link
            to="/"
            className="inline-flex items-center px-5 py-2.5 rounded-xl bg-[#f5f0e8] text-[#0a0f1e] font-semibold text-xs uppercase tracking-wider hover:bg-[#e8e0d0] transition-colors"
          >
            Return to Storefront
          </Link>
        </div>
      </div>
    </main>
  )
}

export function TermsPage() {
  return (
    <PolicyShell title="Terms of Service" subtitle="Effective Date: January 1, 2026">
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">1. Acceptance of Terms</h2>
        <p>
          By accessing or purchasing from StyleStore, you agree to be bound by these Terms of
          Service and all applicable Indian e-commerce and consumer protection regulations.
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">2. Pricing, GST &amp; Payments</h2>
        <p>
          All prices are listed in Indian Rupees (INR) inclusive of applicable Goods and Services
          Tax (GST). Order totals, coupon discounts, and inventory reservations are strictly
          validated on our servers prior to payment capture via Razorpay or Cash on Delivery.
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">3. Intellectual Property</h2>
        <p>
          All bespoke product designs, lookbooks, trademarks, and editorial copy remain the
          exclusive property of StyleStore Atelier.
        </p>
      </section>
    </PolicyShell>
  )
}

export function PrivacyPolicyPage() {
  return (
    <PolicyShell
      title="Privacy Policy (DPDP Act 2023)"
      subtitle="How StyleStore collects, protects, and deletes your personal data."
    >
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">1. Data We Collect</h2>
        <p>
          We collect your name, email address, 10-digit phone number, and delivery addresses solely
          to fulfill orders, issue GST invoices, and send shipment tracking notifications.
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">2. Security &amp; Cookies</h2>
        <p>
          Authentication tokens are stored in HttpOnly, SameSite cookies protected against XSS.
          Passwords are salted and hashed with BCrypt. You may manage optional analytics cookies via
          the cookie consent banner at any time.
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">
          3. Right to Erasure (DPDP Act 2023)
        </h2>
        <p>
          Under India&apos;s Digital Personal Data Protection Act, you may permanently erase your
          account, saved addresses, and personal identifiers from your Account Dashboard
          (&ldquo;Delete My Account &amp; Data&rdquo;) or by contacting our Grievance Officer.
        </p>
      </section>
    </PolicyShell>
  )
}

export function ShippingReturnsPage() {
  return (
    <PolicyShell
      title="Shipping & Returns"
      subtitle="Complimentary express courier on orders above ₹1,499."
    >
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">1. Dispatch &amp; Delivery</h2>
        <p>
          Metro destinations (Mumbai, Delhi NCR, Bengaluru, Hyderabad, Chennai, Kolkata) ship within
          1–2 business days via BlueDart Air Express. National PIN codes deliver in 3–5 business
          days.
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">2. 30-Day Returns &amp; Exchanges</h2>
        <p>
          Unworn garments with original atelier tags may be returned or exchanged for a different
          size within 30 days of delivery directly from your Customer Dashboard, with optional photo
          upload.
        </p>
      </section>
    </PolicyShell>
  )
}

export function ContactPage() {
  return (
    <PolicyShell title="Contact & Grievance Officer" subtitle="Concierge & Statutory Support">
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">Atelier Concierge</h2>
        <p>
          Email: concierge@stylestore.example.com · Phone: +91 22 4000 1994 (Mon–Sat, 10 AM–7 PM
          IST)
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">
          Registered Office &amp; Grievance Officer
        </h2>
        <p>
          StyleStore Atelier Pvt. Ltd., Ballard Estate, Fort, Mumbai 400001, Maharashtra, India.
          Grievance Officer: grievance@stylestore.example.com (resolved within 48 business hours).
        </p>
      </section>
    </PolicyShell>
  )
}

export function FaqPage() {
  return (
    <PolicyShell
      title="Frequently Asked Questions"
      subtitle="Orders, Sizing, Coupons & GST Invoices"
    >
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">Can I check out as a guest?</h2>
        <p>
          Yes. Click &ldquo;Continue as Guest&rdquo; at checkout and enter your email address to
          receive your order confirmation and downloadable GST invoice PDF without creating an
          account.
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">Which coupon codes are active?</h2>
        <p>
          Try <strong>ATELIER10</strong> (10% off orders ₹1,999+), <strong>WELCOME500</strong> (₹500
          off orders ₹2,499+), or <strong>FIRSTORDER</strong> (15% off orders ₹1,499+).
        </p>
      </section>
      <section className="space-y-2">
        <h2 className="text-lg font-semibold text-[#f5f0e8]">How do I download a GST invoice?</h2>
        <p>
          Every completed order includes a &ldquo;Download GST Invoice (PDF)&rdquo; button on the
          Order Confirmation screen and in your Account Order History.
        </p>
      </section>
    </PolicyShell>
  )
}

export function NotFoundPage() {
  return (
    <main className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] flex items-center justify-center px-6 py-16">
      <div className="max-w-md w-full text-center space-y-5">
        <p className="text-xs font-mono uppercase tracking-[0.3em] text-[#c8b88a]">Error 404</p>
        <h1 className="text-4xl font-semibold text-[#f5f0e8]">Page Not Found</h1>
        <p className="text-sm text-[#94a3b8]">
          The requested garment or archive route could not be located. Return to our storefront to
          explore the collection.
        </p>
        <Link
          to="/"
          className="inline-flex items-center px-6 py-3 rounded-xl bg-[#f5f0e8] text-[#0a0f1e] font-semibold text-xs uppercase tracking-wider hover:bg-[#e8e0d0] transition-colors"
        >
          Back to Storefront
        </Link>
      </div>
    </main>
  )
}
