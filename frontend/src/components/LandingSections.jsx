import { useState } from 'react'
import RevealSection from './RevealSection'
import { useTilt3D } from '../lib/useTilt3D'

/* Phosphor Icons (inline SVG) */
const ShieldCheckIcon = () => (
  <svg width="24" height="24" viewBox="0 0 256 256" fill="currentColor" aria-hidden="true">
    <path d="M208,40H48A16,16,0,0,0,32,56v58.78c0,89.61,75.82,119.34,91,124.39a15.53,15.53,0,0,0,10,0c15.2-5.05,91-34.78,91-124.39V56A16,16,0,0,0,208,40Zm0,74.79c0,78.42-66.35,104.62-80,109.18-13.53-4.51-80-30.69-80-109.18V56H208ZM82.34,141.66a8,8,0,0,1,11.32-11.32L112,148.68l50.34-50.34a8,8,0,0,1,11.32,11.32l-56,56a8,8,0,0,1-11.32,0Z" />
  </svg>
)

const TruckIcon = () => (
  <svg width="24" height="24" viewBox="0 0 256 256" fill="currentColor" aria-hidden="true">
    <path d="M255.43,117l-14-35A15.93,15.93,0,0,0,226.58,72H192V64a8,8,0,0,0-8-8H32A16,16,0,0,0,16,72V184a16,16,0,0,0,16,16H49a32,32,0,0,0,62,0h50a32,32,0,0,0,62,0h17a16,16,0,0,0,16-16V120A7.92,7.92,0,0,0,255.43,117ZM192,88h34.58l9.6,24H192ZM32,72H176v64H32ZM80,208a16,16,0,1,1,16-16A16,16,0,0,1,80,208Zm81-24H111a32,32,0,0,0-62,0H32V152H176v12.31A32.11,32.11,0,0,0,161,184Zm31,24a16,16,0,1,1,16-16A16,16,0,0,1,192,208Zm48-24H223a32.06,32.06,0,0,0-31-24V128h48Z" />
  </svg>
)

const ArrowsClockwiseIcon = () => (
  <svg width="24" height="24" viewBox="0 0 256 256" fill="currentColor" aria-hidden="true">
    <path d="M240,56v48a8,8,0,0,1-8,8H184a8,8,0,0,1,0-16H211.4L184.81,71.64l-.25-.24a80,80,0,1,0-1.67,114.78,8,8,0,0,1,11,11.63A95.44,95.44,0,0,1,128,224h-1.32A96,96,0,1,1,195.75,60L224,85.8V56a8,8,0,1,1,16,0Z" />
  </svg>
)

const CreditCardIcon = () => (
  <svg width="24" height="24" viewBox="0 0 256 256" fill="currentColor" aria-hidden="true">
    <path d="M224,48H32A16,16,0,0,0,16,64V192a16,16,0,0,0,16,16H224a16,16,0,0,0,16-16V64A16,16,0,0,0,224,48Zm0,16V88H32V64Zm0,128H32V104H224v88Zm-16-24a8,8,0,0,1-8,8H168a8,8,0,0,1,0-16h32A8,8,0,0,1,208,168Zm-64,0a8,8,0,0,1-8,8H120a8,8,0,0,1,0-16h16A8,8,0,0,1,144,168Z" />
  </svg>
)

const StarIcon = () => (
  <svg width="16" height="16" viewBox="0 0 256 256" fill="currentColor" aria-hidden="true">
    <path d="M234.29,114.85l-45,38.83L203,211.75a16.4,16.4,0,0,1-24.5,17.82L128,198.49,77.47,229.57A16.4,16.4,0,0,1,53,211.75l13.76-58.07-45-38.83A16.46,16.46,0,0,1,31.08,86l59-4.76,22.76-55.08a16.36,16.36,0,0,1,30.27,0l22.75,55.08,59,4.76a16.46,16.46,0,0,1,9.37,28.86Z" />
  </svg>
)

const CaretDownIcon = ({ rotated }) => (
  <svg
    width="18"
    height="18"
    viewBox="0 0 256 256"
    fill="currentColor"
    aria-hidden="true"
    className={`transition-transform duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] ${rotated ? 'rotate-180' : ''}`}
  >
    <path d="M213.66,101.66l-80,80a8,8,0,0,1-11.32,0l-80-80A8,8,0,0,1,53.66,90.34L128,164.69l74.34-74.35a8,8,0,0,1,11.32,11.32Z" />
  </svg>
)

const ArrowRightIcon = () => (
  <svg width="18" height="18" viewBox="0 0 256 256" fill="currentColor" aria-hidden="true">
    <path d="M221.66,133.66l-72,72a8,8,0,0,1-11.32-11.32L196.69,136H40a8,8,0,0,1,0-16H196.69L138.34,61.66a8,8,0,0,1,11.32-11.32l72,72A8,8,0,0,1,221.66,133.66Z" />
  </svg>
)

const BENEFITS = [
  {
    icon: <ShieldCheckIcon />,
    title: 'Verified atelier provenance',
    description:
      'Every garment ships directly from an audited atelier with fabric certification and batch numbering.',
  },
  {
    icon: <TruckIcon />,
    title: 'Insured air courier across India',
    description:
      'Orders above ₹1,499 qualify for complimentary tracked air delivery with live milestone updates.',
  },
  {
    icon: <ArrowsClockwiseIcon />,
    title: '14 day returns and size exchanges',
    description:
      'Request an instant size exchange or full refund directly from your account dashboard with photo verification.',
  },
  {
    icon: <CreditCardIcon />,
    title: 'Protected Razorpay and COD checkout',
    description:
      'Pay via UPI, cards, netbanking, or cash on delivery inside an encrypted, rate limited checkout.',
  },
]

const STEPS = [
  {
    step: '01',
    title: 'Filter by craft and fit',
    description:
      'Search across menswear, womenswear, footwear, and leather goods by category, size, and price range.',
  },
  {
    step: '02',
    title: 'Select your exact variant',
    description:
      'Check live SKU stock for your size and colour, compare the measurement guide, and read verified buyer reviews.',
  },
  {
    step: '03',
    title: 'Track every milestone to your door',
    description:
      'Follow your order from atelier packing through air dispatch to doorstep delivery in real time.',
  },
]

const TESTIMONIALS = [
  {
    name: 'Raghavendra Menon',
    city: 'Bengaluru',
    item: 'Obsidian Tailored Tuxedo Jacket',
    quote:
      'The shoulder drape and 360 GSM wool finish feel like a bespoke Savile Row fitting. Arrived in a garment box within three days.',
  },
  {
    name: 'Ananya Deshmukh',
    city: 'Mumbai',
    item: 'Midnight Noir Silk Bias Gown',
    quote:
      'Needed a size exchange from M to S before an evening gala. The return request was approved the same afternoon.',
  },
  {
    name: 'Vikramaditya Kapoor',
    city: 'New Delhi',
    item: 'Handcrafted Goodyear Brogues',
    quote:
      'Solid Goodyear welted soles and zero break in discomfort. Knowing every seller is verified makes high value purchases easy.',
  },
]

const FAQS = [
  {
    q: 'How do I know every garment is authentic?',
    a: 'All 25 sellers on StyleStore pass identity verification and fabric inspection before listing. Each order ships with an atelier tag and batch record.',
  },
  {
    q: 'What is your return and size exchange policy?',
    a: 'You can request a return or size exchange within 14 days of delivery from your Customer Dashboard. Upload a photo, choose your new size or refund, and our team reviews it within 24 hours.',
  },
  {
    q: 'How fast is delivery and what does shipping cost?',
    a: 'Orders above ₹1,499 ship free via insured air courier across India, typically arriving in 2 to 4 business days. Orders below ₹1,499 carry a flat ₹149 shipping fee.',
  },
  {
    q: 'Which payment methods are supported?',
    a: 'We support Razorpay (UPI, credit cards, debit cards, netbanking) as well as Cash on Delivery on eligible orders.',
  },
  {
    q: 'Can I track my order after placing it?',
    a: 'Yes. Every order includes live six stage tracking from Placed and Confirmed through Packed, Shipped, Out for Delivery, and Delivered.',
  },
  {
    q: 'Who can leave product reviews?',
    a: 'Only customers who have purchased and received an item can submit a verified purchase rating and photo review.',
  },
]

function TiltBenefitCard({ item }) {
  const { cardStyle, onMouseMove, onMouseLeave } = useTilt3D({ maxTilt: 6, scale: 1.02 })
  return (
    <div style={{ perspective: '1000px' }} className="h-full">
      <article
        onMouseMove={onMouseMove}
        onMouseLeave={onMouseLeave}
        style={cardStyle}
        className="h-full rounded-2xl border border-[#1e3a5f] bg-[#111827] p-6 flex flex-col gap-4 hover:border-[#c8b88a] hover:shadow-[0_20px_40px_rgba(0,0,0,0.6)] transition-colors duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]"
      >
        <div
          style={{ transform: 'translateZ(20px)' }}
          className="w-10 h-10 rounded-lg border border-[#1e3a5f] bg-[#162033] text-[#c8b88a] flex items-center justify-center"
        >
          {item.icon}
        </div>
        <h3 style={{ transform: 'translateZ(12px)' }} className="title-2 text-[#f5f0e8]">
          {item.title}
        </h3>
        <p className="body-6 text-[#94a3b8]">{item.description}</p>
      </article>
    </div>
  )
}

export default function LandingSections({ onShopNow }) {
  const [openFaq, setOpenFaq] = useState(0)
  const [enquiry, setEnquiry] = useState({ name: '', email: '', message: '' })
  const [enquiryError, setEnquiryError] = useState('')
  const [enquirySent, setEnquirySent] = useState('')

  const handleEnquirySubmit = e => {
    e.preventDefault()
    setEnquiryError('')
    setEnquirySent('')

    const name = enquiry.name.trim()
    const email = enquiry.email.trim()
    const message = enquiry.message.trim()

    if (!name) {
      setEnquiryError('Please enter your full name.')
      return
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setEnquiryError('Please enter a valid email address.')
      return
    }
    if (message.length < 10) {
      setEnquiryError('Please include at least 10 characters in your message.')
      return
    }

    setEnquirySent(
      `Enquiry received for ${name}. Our concierge will reply to ${email} within one business day.`
    )
    setEnquiry({ name: '', email: '', message: '' })
  }

  return (
    <div className="bg-[#0a0f1e] text-[#f5f0e8]">
      {/* Benefits Section */}
      <section aria-label="Benefits" className="py-24 px-6 sm:px-8 bg-[#0a0f1e]">
        <RevealSection className="max-w-6xl mx-auto">
          <div className="max-w-[680px] mb-12">
            <p className="caption-3 font-mono tracking-widest uppercase text-[#c8b88a] mb-3">
              Why StyleStore
            </p>
            <h2 className="heading-3 sm:heading-2 text-[#f5f0e8]">
              Luxury shopping without the guesswork
            </h2>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {BENEFITS.map(item => (
              <TiltBenefitCard key={item.title} item={item} />
            ))}
          </div>
        </RevealSection>
      </section>

      {/* How It Works Section */}
      <section aria-label="How it works" className="py-24 px-6 sm:px-8 bg-[#111827]">
        <RevealSection className="max-w-6xl mx-auto">
          <div className="max-w-[680px] mb-12">
            <p className="caption-3 font-mono tracking-widest uppercase text-[#c8b88a] mb-3">
              How it works
            </p>
            <h2 className="heading-3 sm:heading-2 text-[#f5f0e8]">
              From atelier rack to your wardrobe in three steps
            </h2>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {STEPS.map(s => (
              <article
                key={s.step}
                className="rounded-2xl border border-[#1e3a5f] bg-[#0a0f1e] p-6 flex flex-col gap-3"
              >
                <span className="caption-3 font-mono text-[#c8b88a]">Step {s.step}</span>
                <h3 className="title-1 text-[#f5f0e8]">{s.title}</h3>
                <p className="body-6 text-[#94a3b8]">{s.description}</p>
              </article>
            ))}
          </div>
        </RevealSection>
      </section>

      {/* Social Proof Section */}
      <section aria-label="Client testimonials" className="py-24 px-6 sm:px-8 bg-[#0a0f1e]">
        <RevealSection className="max-w-6xl mx-auto">
          <div className="max-w-[680px] mb-12">
            <p className="caption-3 font-mono tracking-widest uppercase text-[#c8b88a] mb-3">
              Verified clients
            </p>
            <h2 className="heading-3 sm:heading-2 text-[#f5f0e8]">
              Worn and reviewed by patrons across India
            </h2>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {TESTIMONIALS.map(t => (
              <article
                key={t.name}
                className="rounded-2xl border border-[#1e3a5f] bg-[#111827] p-6 flex flex-col justify-between gap-6"
              >
                <div>
                  <div
                    role="img"
                    className="flex items-center gap-1 text-[#c8b88a] mb-4"
                    aria-label="Rated 5 out of 5"
                  >
                    <StarIcon />
                    <StarIcon />
                    <StarIcon />
                    <StarIcon />
                    <StarIcon />
                  </div>
                  <p className="body-3 text-[#f5f0e8]">"{t.quote}"</p>
                </div>

                <div>
                  <p className="title-4 text-[#f5f0e8]">{t.name}</p>
                  <p className="caption-5 text-[#94a3b8]">
                    {t.city} · Verified purchase: {t.item}
                  </p>
                </div>
              </article>
            ))}
          </div>
        </RevealSection>
      </section>

      {/* FAQ & Risk Reversal Section */}
      <section aria-label="Frequently asked questions" className="py-24 px-6 sm:px-8 bg-[#111827]">
        <RevealSection className="max-w-4xl mx-auto">
          <div className="max-w-[680px] mb-12">
            <p className="caption-3 font-mono tracking-widest uppercase text-[#c8b88a] mb-3">
              Questions and answers
            </p>
            <h2 className="heading-3 sm:heading-2 text-[#f5f0e8]">
              Everything you need to know before you order
            </h2>
          </div>

          <div className="space-y-4">
            {FAQS.map((item, idx) => {
              const isOpen = openFaq === idx
              return (
                <div
                  key={item.q}
                  className="rounded-2xl border border-[#1e3a5f] bg-[#0a0f1e] overflow-hidden"
                >
                  <button
                    type="button"
                    onClick={() => setOpenFaq(isOpen ? -1 : idx)}
                    aria-expanded={isOpen}
                    className="w-full px-6 py-4 text-left flex items-center justify-between gap-4 hover:bg-[#162033] transition-colors duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#c8b88a]"
                  >
                    <span className="title-3 text-[#f5f0e8]">{item.q}</span>
                    <span className="text-[#c8b88a] shrink-0">
                      <CaretDownIcon rotated={isOpen} />
                    </span>
                  </button>
                  {isOpen && (
                    <div className="px-6 pb-4">
                      <p className="body-6 text-[#94a3b8]">{item.a}</p>
                    </div>
                  )}
                </div>
              )
            })}
          </div>
        </RevealSection>
      </section>

      {/* Concierge Contact / Enquiry Form */}
      <section
        id="contact"
        aria-label="Concierge enquiry"
        className="py-24 px-6 sm:px-8 bg-[#0a0f1e]"
      >
        <RevealSection className="max-w-2xl mx-auto">
          <div className="rounded-2xl border border-[#1e3a5f] bg-[#111827] p-6 sm:p-8">
            <p className="caption-3 font-mono tracking-widest uppercase text-[#c8b88a] mb-2">
              Private concierge
            </p>
            <h2 className="heading-4 text-[#f5f0e8]">Request sizing advice or custom tailoring</h2>
            <p className="body-6 text-[#94a3b8] mt-2">
              Share your measurements or occasion and our stylist team will respond within one
              business day.
            </p>

            <form onSubmit={handleEnquirySubmit} noValidate className="mt-6 space-y-4">
              <div>
                <label htmlFor="enquiry-name" className="title-4 text-[#f5f0e8] block mb-2">
                  Full name
                </label>
                <input
                  id="enquiry-name"
                  type="text"
                  value={enquiry.name}
                  onChange={e => setEnquiry({ ...enquiry, name: e.target.value })}
                  placeholder="Raghavendra Menon"
                  className="w-full rounded-xl border border-[#1e3a5f] bg-[#0a0f1e] px-4 py-2 text-[#f5f0e8] placeholder-[#5a6480] body-6 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#c8b88a]"
                />
              </div>

              <div>
                <label htmlFor="enquiry-email" className="title-4 text-[#f5f0e8] block mb-2">
                  Email address
                </label>
                <input
                  id="enquiry-email"
                  type="email"
                  value={enquiry.email}
                  onChange={e => setEnquiry({ ...enquiry, email: e.target.value })}
                  placeholder="name@example.com"
                  className="w-full rounded-xl border border-[#1e3a5f] bg-[#0a0f1e] px-4 py-2 text-[#f5f0e8] placeholder-[#5a6480] body-6 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#c8b88a]"
                />
              </div>

              <div>
                <label htmlFor="enquiry-msg" className="title-4 text-[#f5f0e8] block mb-2">
                  How can we help
                </label>
                <textarea
                  id="enquiry-msg"
                  rows={3}
                  value={enquiry.message}
                  onChange={e => setEnquiry({ ...enquiry, message: e.target.value })}
                  placeholder="Tell us about sizing, fabric care, or a bespoke order"
                  className="w-full rounded-xl border border-[#1e3a5f] bg-[#0a0f1e] px-4 py-2 text-[#f5f0e8] placeholder-[#5a6480] body-6 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#c8b88a]"
                />
              </div>

              {enquiryError && (
                <p role="alert" className="body-6 text-rose-400">
                  {enquiryError}
                </p>
              )}

              {enquirySent && (
                <p role="status" className="body-6 text-emerald-400">
                  {enquirySent}
                </p>
              )}

              <button
                type="submit"
                className="button-md rounded-xl bg-[#f5f0e8] text-[#0a0f1e] px-4 py-2 hover:bg-[#e8e0d0] active:scale-[0.98] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#c8b88a]"
              >
                Send enquiry
              </button>
            </form>
          </div>
        </RevealSection>
      </section>

      {/* Final CTA Section — mirrors the Hero */}
      <section
        aria-label="Final call to action"
        className="py-24 px-6 sm:px-8 bg-[#111827] text-center"
      >
        <RevealSection className="max-w-[680px] mx-auto">
          <h2 className="heading-3 sm:heading-2 text-[#f5f0e8]">Ready to elevate your wardrobe</h2>
          <p className="body-3 text-[#94a3b8] mt-4">
            Browse over 1,240 curated pieces with complimentary insured shipping above ₹1,499 and 14
            day returns.
          </p>
          <div className="mt-8">
            <button
              type="button"
              onClick={onShopNow}
              className="button-md inline-flex items-center gap-2 rounded-xl bg-[#f5f0e8] text-[#0a0f1e] px-6 py-3 hover:bg-[#e8e0d0] active:scale-[0.98] transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#c8b88a]"
            >
              Shop the collection
              <ArrowRightIcon />
            </button>
          </div>
        </RevealSection>
      </section>
    </div>
  )
}
