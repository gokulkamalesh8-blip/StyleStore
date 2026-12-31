import { useState, useEffect, useRef, lazy, Suspense } from 'react'
import { Routes, Route, Link, useLocation, useNavigate } from 'react-router-dom'
import Navbar from './components/Navbar'
import LandingHero from './components/LandingHero'
import CollectionsRow from './components/CollectionsRow'
import FieldhouseShowcase from './components/FieldhouseShowcase'
import TaglineReveal from './components/TaglineReveal'
import CookieConsentBanner from './components/CookieConsentBanner'
import { ShieldCheck } from 'lucide-react'
import { useAuth } from './context/AuthContext'
import { useWishlist } from './context/WishlistContext'
import { useCart } from './context/CartContext'
import { api, API_BASE } from './lib/api'

// Code-split heavy modals, drawers, and dashboards via React.lazy
const ProductDetailsModal = lazy(() => import('./components/ProductDetailsModal'))
const SizeGuideModal = lazy(() => import('./components/SizeGuideModal'))
const CartDrawer = lazy(() => import('./components/CartDrawer'))
const WishlistDrawer = lazy(() => import('./components/WishlistDrawer'))
const CheckoutModal = lazy(() => import('./components/CheckoutModal'))
const OrderSuccessModal = lazy(() => import('./components/OrderSuccessModal'))
const AdminDashboardModal = lazy(() => import('./components/AdminDashboardModal'))
const AuthModal = lazy(() => import('./components/AuthModal'))
const AuthLinkHandler = lazy(() => import('./components/AuthLinkHandler'))
const CustomerDashboard = lazy(() => import('./components/dashboard/CustomerDashboard'))
const PaymentModal = lazy(() => import('./components/payment/PaymentModal'))
const OrderTrackingModal = lazy(() => import('./components/OrderTrackingModal'))
const SellerDashboardModal = lazy(() => import('./components/SellerDashboardModal'))

// Code-split secondary routes via React.lazy
const CollectionPage = lazy(() => import('./pages/CollectionPage'))
const LookbookPage = lazy(() => import('./pages/LookbookPage'))
const TermsPage = lazy(() =>
  import('./components/PolicyPages').then(m => ({ default: m.TermsPage }))
)
const PrivacyPolicyPage = lazy(() =>
  import('./components/PolicyPages').then(m => ({ default: m.PrivacyPolicyPage }))
)
const ShippingReturnsPage = lazy(() =>
  import('./components/PolicyPages').then(m => ({ default: m.ShippingReturnsPage }))
)
const ContactPage = lazy(() =>
  import('./components/PolicyPages').then(m => ({ default: m.ContactPage }))
)
const FaqPage = lazy(() => import('./components/PolicyPages').then(m => ({ default: m.FaqPage })))
const NotFoundPage = lazy(() =>
  import('./components/PolicyPages').then(m => ({ default: m.NotFoundPage }))
)

// Code-split below-the-fold storefront sections via React.lazy
const ProductBrowser = lazy(() => import('./components/search/ProductBrowser'))
const LandingSections = lazy(() => import('./components/LandingSections'))

export default function App() {
  const { user, loading: authLoading, isAdmin } = useAuth()
  const { has: isWishlisted, toggle: toggleWishlist, count: wishlistCount } = useWishlist()
  const { itemCount: cartCount, add: addToCart, clear: clearCart } = useCart()

  const location = useLocation()
  const navigate = useNavigate()
  const isAdminRoute = location.pathname.startsWith('/admin')

  useEffect(() => {
    const titles = {
      '/': 'StyleStore | Tailored Luxury Fashion',
      '/admin': 'Admin Console | StyleStore',
      '/terms': 'Terms of Service | StyleStore',
      '/privacy': 'Privacy Policy (DPDP Act) | StyleStore',
      '/shipping-returns': 'Shipping & Returns | StyleStore',
      '/contact': 'Contact & Grievance Officer | StyleStore',
      '/faq': 'Frequently Asked Questions | StyleStore',
    }
    document.title = titles[location.pathname] || 'Page Not Found | StyleStore'
  }, [location.pathname])

  const navigateHome = () => {
    navigate('/')
  }

  const [categories, setCategories] = useState([])
  const [products, setProducts] = useState([])
  const [selectedNavCategory, setSelectedNavCategory] = useState('all')
  const [navSearchTerm, setNavSearchTerm] = useState('')

  // Modal controls
  const [selectedProduct, setSelectedProduct] = useState(null)
  const [isSizeGuideOpen, setIsSizeGuideOpen] = useState(false)
  const [isCartOpen, setIsCartOpen] = useState(false)
  const [isWishlistOpen, setIsWishlistOpen] = useState(false)
  const [isCheckoutOpen, setIsCheckoutOpen] = useState(false)
  const [checkoutCustomItems, setCheckoutCustomItems] = useState(null)
  const [isAdminOpen, setIsAdminOpen] = useState(false)
  const [isSellerOpen, setIsSellerOpen] = useState(false)
  const [isAuthOpen, setIsAuthOpen] = useState(false)
  const [isDashOpen, setIsDashOpen] = useState(false)
  const [placedOrder, setPlacedOrder] = useState(null)
  const [payOrder, setPayOrder] = useState(null)
  const [isTrackingOpen, setIsTrackingOpen] = useState(false)
  const [trackingOrderId, setTrackingOrderId] = useState(null)

  const catalogRef = useRef(null)

  useEffect(() => {
    api('/api/categories', { auth: false })
      .then(setCategories)
      .catch(() => {})

    api('/api/products?size=50', { auth: false })
      .then(res => setProducts(res?.content || (Array.isArray(res) ? res : [])))
      .catch(() => {})
  }, [])

  const scrollToCatalog = () => {
    const el = document.getElementById('catalog')
    if (el) el.scrollIntoView({ behavior: 'smooth' })
  }

  // Handle direct buy now (skips cart)
  const handleDirectBuyNow = cartItem => {
    setSelectedProduct(null)
    setCheckoutCustomItems([cartItem])
    setIsCheckoutOpen(true)
  }

  // Dedicated /admin route â€” protected by login & ADMIN role (not exposed in public storefront)
  if (isAdminRoute) {
    if (authLoading) {
      return (
        <div className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] flex items-center justify-center font-mono text-sm">
          Verifying administrator session...
        </div>
      )
    }

    if (!user) {
      return (
        <div className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] flex items-center justify-center p-6">
          <div className="max-w-md w-full rounded-2xl border border-[#1e3a5f] bg-[#111827] p-8 text-center space-y-5">
            <ShieldCheck className="w-10 h-10 text-[#c8b88a] mx-auto" />
            <h1 className="heading-4 text-[#f5f0e8]">Administrator Sign In</h1>
            <p className="body-6 text-[#94a3b8]">
              Sign in with an authorized administrator account to access the StyleStore command
              console.
            </p>
            <div className="flex flex-col gap-3">
              <button
                onClick={() => setIsAuthOpen(true)}
                className="button-md rounded-xl bg-[#f5f0e8] text-[#0a0f1e] px-5 py-2.5 hover:bg-[#e8e0d0]"
              >
                Sign in as Admin
              </button>
              <button
                onClick={navigateHome}
                className="button-sm text-[#94a3b8] hover:text-[#f5f0e8]"
              >
                Return to storefront
              </button>
            </div>
          </div>
          <Suspense fallback={null}>
            <AuthModal open={isAuthOpen} onClose={() => setIsAuthOpen(false)} />
          </Suspense>
        </div>
      )
    }

    if (!isAdmin) {
      return (
        <div className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] flex items-center justify-center p-6">
          <div className="max-w-md w-full rounded-2xl border border-rose-900/60 bg-[#111827] p-8 text-center space-y-5">
            <ShieldCheck className="w-10 h-10 text-rose-400 mx-auto" />
            <h1 className="heading-4 text-[#f5f0e8]">Access Denied (403)</h1>
            <p className="body-6 text-[#94a3b8]">
              Your account ({user.email}) does not have the ADMIN role required for this route.
            </p>
            <button
              onClick={navigateHome}
              className="button-md rounded-xl bg-[#f5f0e8] text-[#0a0f1e] px-5 py-2.5 hover:bg-[#e8e0d0]"
            >
              Return to storefront
            </button>
          </div>
        </div>
      )
    }

    return (
      <div className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8]">
        <Suspense
          fallback={<div className="p-8 font-mono text-sm">Loading command console...</div>}
        >
          <AdminDashboardModal
            isOpen={true}
            onClose={navigateHome}
            products={products}
            onRefreshCatalog={() => {
              api('/api/products?size=50', { auth: false })
                .then(res => setProducts(res?.content || (Array.isArray(res) ? res : [])))
                .catch(() => {})
            }}
          />
        </Suspense>
      </div>
    )
  }

  const storefront = (
    <div className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] flex flex-col selection:bg-[#f5f0e8] selection:text-[#0a0f1e]">
      {/* Skip to content link for keyboard accessibility */}
      <a
        href="#catalog"
        className="sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-50 focus:px-4 focus:py-2 focus:rounded-xl focus:bg-[#f5f0e8] focus:text-[#0a0f1e] button-sm"
      >
        Skip to content
      </a>

      {/* Email / Password Reset Token Handler */}
      <Suspense fallback={null}>
        <AuthLinkHandler onSignIn={() => setIsAuthOpen(true)} />
      </Suspense>

      {/* Luxury Navigation Bar */}
      <Navbar
        categories={categories}
        selectedCategory={selectedNavCategory}
        searchTerm={navSearchTerm}
        onSearchChange={val => {
          setNavSearchTerm(val)
          scrollToCatalog()
        }}
        cartCount={cartCount}
        onOpenCart={() => setIsCartOpen(true)}
        wishlistCount={wishlistCount}
        onOpenWishlist={() => setIsWishlistOpen(true)}
        onOpenAdmin={() => setIsAdminOpen(true)}
        onOpenSeller={() => setIsSellerOpen(true)}
        user={user}
        onOpenAuth={() => setIsAuthOpen(true)}
        onOpenDashboard={() => setIsDashOpen(true)}
        onOpenTracking={() => {
          setTrackingOrderId(null)
          setIsTrackingOpen(true)
        }}
        onSelectCategory={catId => {
          setSelectedNavCategory(catId)
          scrollToCatalog()
        }}
      />

      <FieldhouseShowcase
        products={products}
        onOpenCart={() => setIsCartOpen(true)}
        onSelectProduct={setSelectedProduct}
      />

      {/* Skill-Compliant Hero Section */}
      <LandingHero onShopNow={scrollToCatalog} />
      <CollectionsRow />

      {/* Mandatory Word-by-Word Tagline Reveal */}
      <TaglineReveal />

      {/* Main Vault / Product Browser (Search + Filter + Facets) */}
      <main id="catalog" ref={catalogRef}>
        <Suspense
          fallback={
            <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
              <div className="h-64 rounded-2xl border border-[#1e3a5f]/50 bg-[#111827]/60 flex items-center justify-center text-sm font-mono text-[#94a3b8]">
                Loading curated catalog...
              </div>
            </div>
          }
        >
          <ProductBrowser
            externalCategoryId={selectedNavCategory === 'all' ? null : Number(selectedNavCategory)}
            externalSearchTerm={navSearchTerm}
            onOpenProduct={product => setSelectedProduct(product)}
            onToggleWishlist={productId => toggleWishlist(productId)}
            isWishlisted={productId => isWishlisted(productId)}
          />
        </Suspense>
      </main>

      {/* Benefits, How It Works, Testimonials, FAQ, Concierge Enquiry, Final CTA */}
      <Suspense
        fallback={
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
            <div className="h-40 rounded-2xl border border-[#1e3a5f]/40 bg-[#111827]/40 flex items-center justify-center text-xs font-mono text-[#94a3b8]">
              Loading atelier showcase...
            </div>
          </div>
        }
      >
        <LandingSections onShopNow={scrollToCatalog} />
      </Suspense>

      {/* Product Details Modal */}
      <Suspense fallback={null}>
        <ProductDetailsModal
          product={selectedProduct}
          onClose={() => setSelectedProduct(null)}
          onAddToCart={async item => {
            try {
              await addToCart({
                product: selectedProduct,
                size: item.selectedSize,
                colour: item.selectedColor,
                quantity: item.quantity,
              })
              setSelectedProduct(null)
              setIsCartOpen(true)
            } catch (err) {
              alert(err.message)
            }
          }}
          onDirectBuyNow={handleDirectBuyNow}
          isWishlisted={selectedProduct ? isWishlisted(selectedProduct.id) : false}
          onToggleWishlist={() => selectedProduct && toggleWishlist(selectedProduct.id)}
          onOpenSizeGuide={() => setIsSizeGuideOpen(true)}
        />

        {/* Size Guide Modal */}
        <SizeGuideModal isOpen={isSizeGuideOpen} onClose={() => setIsSizeGuideOpen(false)} />

        {/* Cart Drawer */}
        <CartDrawer
          isOpen={isCartOpen}
          onClose={() => setIsCartOpen(false)}
          onProceedToCheckout={() => {
            setIsCartOpen(false)
            setCheckoutCustomItems(null)
            setIsCheckoutOpen(true)
          }}
        />

        {/* Wishlist Drawer */}
        <WishlistDrawer
          isOpen={isWishlistOpen}
          onClose={() => setIsWishlistOpen(false)}
          wishlist={products.filter(p => isWishlisted(p.id))}
          onRemoveWishlist={id => toggleWishlist(id)}
          onSelectProduct={product => {
            setSelectedProduct(product)
            setIsWishlistOpen(false)
          }}
        />

        {/* Checkout Modal */}
        <CheckoutModal
          isOpen={isCheckoutOpen}
          items={checkoutCustomItems}
          onClose={() => {
            setIsCheckoutOpen(false)
            setCheckoutCustomItems(null)
          }}
          onInitiatePayment={orderInfo => {
            setPayOrder(orderInfo)
          }}
          onOrderSuccess={orderData => {
            clearCart()
            setPlacedOrder(orderData)
          }}
        />

        {/* Payment Gateway Modal (Phase 5 Razorpay & COD) */}
        <PaymentModal
          open={!!payOrder}
          order={payOrder}
          onClose={() => setPayOrder(null)}
          onSignIn={() => {
            setPayOrder(null)
            setIsAuthOpen(true)
          }}
          onDone={result => {
            setPayOrder(null)
            clearCart()
            setPlacedOrder({
              id: result.orderId,
              status: result.status,
              message: result.message,
            })
          }}
        />

        {/* Order Success Modal */}
        <OrderSuccessModal order={placedOrder} onClose={() => setPlacedOrder(null)} />

        {/* Auth Modal (Phase 1) */}
        <AuthModal open={isAuthOpen} onClose={() => setIsAuthOpen(false)} />

        {/* Customer Dashboard (Phase 2) */}
        <CustomerDashboard
          open={isDashOpen}
          onClose={() => setIsDashOpen(false)}
          onOpenProduct={id => {
            const found = products.find(p => p.id === id)
            if (found) setSelectedProduct(found)
          }}
          onPayNow={order => {
            setIsDashOpen(false)
            setPayOrder(order)
          }}
          onTrackOrder={orderId => {
            setTrackingOrderId(orderId)
            setIsTrackingOpen(true)
          }}
        />

        {/* Luxury Public / Customer Order Tracking Modal */}
        <OrderTrackingModal
          open={isTrackingOpen}
          initialOrderId={trackingOrderId}
          onClose={() => {
            setIsTrackingOpen(false)
            setTrackingOrderId(null)
          }}
        />

        {/* Admin Dashboard */}
        <AdminDashboardModal
          isOpen={isAdminOpen}
          onClose={() => setIsAdminOpen(false)}
          products={products}
          onRefreshCatalog={() => {
            api('/api/products?size=50', { auth: false })
              .then(res => setProducts(res?.content || (Array.isArray(res) ? res : [])))
              .catch(() => {})
          }}
        />

        {/* Multi-Vendor Seller Studio Modal */}
        <SellerDashboardModal isOpen={isSellerOpen} onClose={() => setIsSellerOpen(false)} />
      </Suspense>

      {/* Luxury Footer */}
      <footer className="bg-[#0a0f1e] text-[#94a3b8] text-xs font-mono border-t border-[#1e3a5f] pt-16 pb-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 md:grid-cols-4 gap-10 mb-12">
            <div>
              <span className="text-xl tracking-[0.25em] font-semibold text-[#f5f0e8] block mb-2">
                STYLESTORE
              </span>
              <p className="text-[#94a3b8] leading-relaxed text-xs">
                Haute couture atelier engineered from pure obsidian cotton, midnight silk, and
                virgin wool.
              </p>
            </div>

            <div>
              <h2 className="text-[#f5f0e8] font-semibold uppercase tracking-widest text-[11px] mb-3">
                Atelier Collections
              </h2>
              <ul className="space-y-2 text-[#94a3b8]">
                <li>
                  <button
                    onClick={scrollToCatalog}
                    className="hover:text-[#f5f0e8] transition-colors"
                  >
                    Men's Obsidian
                  </button>
                </li>
                <li>
                  <button
                    onClick={scrollToCatalog}
                    className="hover:text-[#f5f0e8] transition-colors"
                  >
                    Women's Noir Silk
                  </button>
                </li>
                <li>
                  <button
                    onClick={scrollToCatalog}
                    className="hover:text-[#f5f0e8] transition-colors"
                  >
                    Goodyear Footwear
                  </button>
                </li>
                <li>
                  <button
                    onClick={scrollToCatalog}
                    className="hover:text-[#f5f0e8] transition-colors"
                  >
                    Full Grain Leather
                  </button>
                </li>
              </ul>
            </div>

            <div>
              <h2 className="text-[#f5f0e8] font-semibold uppercase tracking-widest text-[11px] mb-3">
                Client Services
              </h2>
              <ul className="space-y-2 text-[#94a3b8]">
                <li>
                  <button
                    onClick={() => (user ? setIsDashOpen(true) : setIsAuthOpen(true))}
                    className="hover:text-[#f5f0e8] transition-colors"
                  >
                    Private Client Dossier
                  </button>
                </li>
                <li>
                  <button
                    onClick={() => setIsSizeGuideOpen(true)}
                    className="hover:text-[#f5f0e8] transition-colors"
                  >
                    Measurement Chart
                  </button>
                </li>
                <li>
                  <button
                    onClick={() => {
                      setTrackingOrderId(null)
                      setIsTrackingOpen(true)
                    }}
                    className="hover:text-[#f5f0e8] transition-colors"
                  >
                    Order Tracking System
                  </button>
                </li>
                <li>
                  <button
                    onClick={() => setIsSellerOpen(true)}
                    className="hover:text-[#f5f0e8] transition-colors text-[#c8b88a]"
                  >
                    Seller Studio &amp; Commission
                  </button>
                </li>
                <li>
                  <a href="#contact" className="hover:text-[#f5f0e8] transition-colors">
                    Concierge Enquiry
                  </a>
                </li>
              </ul>
            </div>

            <div>
              <h2 className="text-[#f5f0e8] font-semibold uppercase tracking-widest text-[11px] mb-3">
                Architectural API
              </h2>
              <p className="text-[#94a3b8] mb-4 text-xs leading-relaxed">
                Explore live interactive REST endpoints, OpenAPI schemas, and JSON responses.
              </p>
              <div className="flex flex-col gap-2">
                <a
                  href={`${API_BASE}/swagger-ui/index.html`}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center justify-center gap-2 px-4 py-2 bg-[#111827] border border-[#1e3a5f] text-[#f5f0e8] rounded-xl hover:border-[#c8b88a] transition-colors"
                >
                  Interactive Swagger UI â†—
                </a>
              </div>
            </div>
          </div>

          <div className="border-t border-[#1e3a5f] pt-6 flex flex-col sm:flex-row items-center justify-between text-xs text-[#94a3b8] gap-4">
            <p>© 2026 StyleStore. Engineered with Java 21, Spring Boot, MySQL &amp; React.</p>
            <div className="flex flex-wrap items-center gap-5">
              <Link to="/privacy" className="hover:text-[#f5f0e8] transition-colors">
                Privacy Policy
              </Link>
              <Link to="/terms" className="hover:text-[#f5f0e8] transition-colors">
                Terms of Service
              </Link>
              <Link to="/shipping-returns" className="hover:text-[#f5f0e8] transition-colors">
                Shipping &amp; Returns
              </Link>
              <Link to="/faq" className="hover:text-[#f5f0e8] transition-colors">
                FAQ
              </Link>
              <Link to="/contact" className="hover:text-[#f5f0e8] transition-colors">
                Contact
              </Link>
            </div>
          </div>
        </div>
      </footer>
    </div>
  )

  return (
    <>
      <Suspense
        fallback={
          <div className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] flex items-center justify-center font-mono text-sm">
            Loading page...
          </div>
        }
      >
        <Routes>
          <Route path="/" element={storefront} />
          <Route
            path="/lookbook"
            element={
              <LookbookPage
                products={products}
                onOpenCart={() => setIsCartOpen(true)}
                onSelectProduct={setSelectedProduct}
              />
            }
          />
          <Route path="/collections/:slug" element={<CollectionPage />} />
          <Route path="/terms" element={<TermsPage />} />
          <Route path="/privacy" element={<PrivacyPolicyPage />} />
          <Route path="/shipping-returns" element={<ShippingReturnsPage />} />
          <Route path="/contact" element={<ContactPage />} />
          <Route path="/faq" element={<FaqPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </Suspense>
      <CookieConsentBanner />
    </>
  )
}
