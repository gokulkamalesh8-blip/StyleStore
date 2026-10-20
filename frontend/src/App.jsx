
import { useEffect, useState } from 'react'
import './App.css'

const API_URL = 'http://localhost:8080/api'

function App() {
  const [products, setProducts] = useState([])
  const [categories, setCategories] = useState([])
  const [selectedCategory, setSelectedCategory] = useState('all')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [selectedProduct, setSelectedProduct] = useState(null)
  const [cart, setCart] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem('stylestore-cart')) || []
    } catch {
      return []
    }
  })
  const [cartOpen, setCartOpen] = useState(false)

  const [checkoutOpen, setCheckoutOpen] = useState(false)
  const [checkoutLoading, setCheckoutLoading] = useState(false)
  const [checkoutMessage, setCheckoutMessage] = useState('')


  const [customerName, setCustomerName] = useState('')
  const [phoneNumber, setPhoneNumber] = useState('')
  const [deliveryAddress, setDeliveryAddress] = useState('')



  useEffect(() => {
    localStorage.setItem('stylestore-cart', JSON.stringify(cart))
  }, [cart])

  useEffect(() => {
    async function loadStore() {
      try {
        const [productResponse, categoryResponse] = await Promise.all([
          fetch(`${API_URL}/products`),
          fetch(`${API_URL}/categories`),
        ])

        if (!productResponse.ok || !categoryResponse.ok) {
          throw new Error('Could not load store data.')
        }

        const productData = await productResponse.json()
        const categoryData = await categoryResponse.json()

        setProducts(Array.isArray(productData) ? productData : [])
        setCategories(Array.isArray(categoryData) ? categoryData : [])
      } catch {
        setError('Unable to connect to the backend. Check that Spring Boot is running on port 8080.')
      } finally {
        setLoading(false)
      }
    }

    loadStore()
  }, [])

  const filteredProducts = products.filter((product) => {
    const matchesCategory =
        selectedCategory === 'all' ||
        String(product.categoryId) === selectedCategory

    const matchesSearch = `${product.name ?? ''} ${product.categoryName ?? ''}`
        .toLowerCase()
        .includes(search.toLowerCase())

    return matchesCategory && matchesSearch
  })

  const addToCart = (product) => {
    setCart((currentCart) => {
      const existing = currentCart.find((item) => item.id === product.id)

      if (existing) {
        return currentCart.map((item) =>
            item.id === product.id
                ? { ...item, quantity: item.quantity + 1 }
                : item,
        )
      }

      return [...currentCart, { ...product, quantity: 1 }]
    })

    setSelectedProduct(null)
    setCartOpen(true)
  }

  const changeQuantity = (productId, amount) => {
    setCart((currentCart) =>
        currentCart
            .map((item) =>
                item.id === productId
                    ? { ...item, quantity: item.quantity + amount }
                    : item,
            )
            .filter((item) => item.quantity > 0),
    )
  }

  const removeFromCart = (productId) => {
    setCart((currentCart) =>
        currentCart.filter((item) => item.id !== productId)
    )
  }

  const cartCount = cart.reduce((total, item) => total + item.quantity, 0)
  const cartTotal = cart.reduce(
      (total, item) => total + Number(item.price || 0) * item.quantity,
      0,
  )

  const money = (value) =>
      `₹${Number(value || 0).toLocaleString('en-IN')}`

  const placeOrder = async (event) => {
    event.preventDefault()

    setCheckoutLoading(true)
    setCheckoutMessage('')

    try {
      const response = await fetch(`${API_URL}/orders/checkout`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          customerName,
          phoneNumber,
          deliveryAddress,
          items: cart.map((item) => ({
            productId: item.id,
            quantity: item.quantity,
          })),
        }),
      })

      const data = await response.json()

      if (!response.ok) {
        throw new Error(data.message || 'Unable to place order.')
      }

      setCheckoutMessage(
          `Order #${data.orderId} placed successfully!`
      )
      setCart([])
      setCustomerName('')
      setPhoneNumber('')
      setDeliveryAddress('')
      setCheckoutOpen(false)
      setCartOpen(false)
    } catch (error) {
      setCheckoutMessage(
          error.message || 'Unable to place order.'
      )
    } finally {
      setCheckoutLoading(false)
    }
  }

  return (
      <div className="store">
        {checkoutMessage && (
            <p className="order-message" role="status">
              {checkoutMessage}
            </p>
        )}
        <div className="announcement">
          NEW SEASON, NEW STYLE — DISCOVER YOUR LOOK
        </div>

        <header className="navbar">
          <a className="brand" href="#home">
            STYLE<span>STORE.</span>
          </a>

          <nav className="nav-links">
            <a href="#home">Home</a>
            <a href="#categories">Categories</a>
            <a href="#products">Shop</a>
          </nav>

          <button className="cart-button" onClick={() => setCartOpen(true)}>
            Bag <span>({cartCount})</span>
          </button>
        </header>

        <main>
          <section className="hero" id="home">
            <div className="hero-content">
              <p className="eyebrow">YOUR STYLE. YOUR STORY.</p>
              <h1>Wear what<br /><span>moves you.</span></h1>
              <p className="hero-description">
                Discover everyday essentials and timeless pieces made for your own
                kind of style.
              </p>
              <a className="primary-button" href="#products">
                Shop the collection <span>→</span>
              </a>
              <div className="hero-note">
                <span className="status-dot" />
                Fresh styles. Everyday confidence.
              </div>
            </div>

            <div className="hero-art">
              <div className="hero-image">
                <img
                    src="https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=1100&q=85"
                    alt="Fashion collection"
                />
              </div>
              <div className="image-tag">
                <span>THE NEW EDIT</span>
                <strong>Find your fit.</strong>
              </div>
              <div className="hero-number">01 / STYLE COLLECTION</div>
            </div>
          </section>

          <section className="category-section" id="categories">
            <div className="section-heading">
              <div>
                <p className="eyebrow">EXPLORE YOUR STYLE</p>
                <h2>Shop by category</h2>
              </div>
              <p className="section-note">The right pieces make all the difference.</p>
            </div>

            <div className="category-list">
              <button
                  className={selectedCategory === 'all' ? 'category-chip active' : 'category-chip'}
                  onClick={() => setSelectedCategory('all')}
              >
                All products
              </button>

              {categories.map((category) => (
                  <button
                      key={category.id}
                      className={
                        selectedCategory === String(category.id)
                            ? 'category-chip active'
                            : 'category-chip'
                      }
                      onClick={() => setSelectedCategory(String(category.id))}
                  >
                    {category.name}
                  </button>
              ))}
            </div>
          </section>

          <section className="products-section" id="products">
            <div className="section-heading products-heading">
              <div>
                <p className="eyebrow">CURATED FOR YOU</p>
                <h2>Our collection</h2>
              </div>
              <label className="search-box">
                <span>⌕</span>
                <input
                    type="search"
                    placeholder="Search products..."
                    value={search}
                    onChange={(event) => setSearch(event.target.value)}
                />
              </label>
            </div>

            {loading && <p className="message">Loading the collection...</p>}
            {!loading && error && <p className="message">{error}</p>}
            {!loading && !error && filteredProducts.length === 0 && (
                <p className="message">No products found.</p>
            )}

            {!loading && !error && (
                <div className="product-grid">
                  {filteredProducts.map((product) => (
                      <article className="product-card" key={product.id}>
                        <button
                            className="product-image product-image-button"
                            onClick={() => setSelectedProduct(product)}
                            aria-label={`View ${product.name}`}
                        >
                          {product.imageUrl ? (
                              <img src={product.imageUrl} alt={product.name} loading="lazy" />
                          ) : (
                              <div className="image-placeholder">STYLESTORE</div>
                          )}
                          <span className="product-badge">View details ↗</span>
                        </button>

                        <div className="product-info">
                          <p className="product-category">{product.categoryName}</p>
                          <button
                              className="product-title-button"
                              onClick={() => setSelectedProduct(product)}
                          >
                            {product.name}
                          </button>
                          <p className="product-description">{product.description}</p>
                          <div className="product-bottom">
                            <strong>{money(product.price)}</strong>
                            <button
                                className="add-button"
                                onClick={() => addToCart(product)}
                                disabled={product.inStock === false}
                            >
                              {product.inStock === false ? 'Sold out' : 'Add to bag +'}
                            </button>
                          </div>
                        </div>
                      </article>
                  ))}
                </div>
            )}
          </section>

          <section className="style-banner">
            <p className="eyebrow">LESS ORDINARY. MORE YOU.</p>
            <h2>Make everyday your runway.</h2>
            <a href="#products">Find your next favourite →</a>
          </section>
        </main>

        <footer className="footer">
          <a className="brand" href="#home">STYLE<span>STORE.</span></a>
          <p>Everyday fashion. Your personal style.</p>
          <span>© {new Date().getFullYear()} StyleStore</span>
        </footer>

        {selectedProduct && (
            <div className="overlay" onClick={() => setSelectedProduct(null)}>
              <section
                  className="detail-modal"
                  role="dialog"
                  aria-modal="true"
                  aria-label={selectedProduct.name}
                  onClick={(event) => event.stopPropagation()}
              >
                <button
                    className="close-button"
                    onClick={() => setSelectedProduct(null)}
                    aria-label="Close product details"
                >
                  ×
                </button>

                <img
                    className="detail-image"
                    src={selectedProduct.imageUrl}
                    alt={selectedProduct.name}
                />

                <div className="detail-content">
                  <p className="eyebrow">{selectedProduct.categoryName}</p>
                  <h2>{selectedProduct.name}</h2>
                  <p className="detail-description">{selectedProduct.description}</p>
                  <strong className="detail-price">{money(selectedProduct.price)}</strong>

                  {selectedProduct.availableSizes?.length > 0 && (
                      <p className="detail-meta">
                        <b>Available sizes:</b> {selectedProduct.availableSizes.join(', ')}
                      </p>
                  )}

                  {selectedProduct.availableColors?.length > 0 && (
                      <p className="detail-meta">
                        <b>Available colors:</b> {selectedProduct.availableColors.join(', ')}
                      </p>
                  )}

                  <button
                      className="primary-button detail-add"
                      onClick={() => addToCart(selectedProduct)}
                      disabled={selectedProduct.inStock === false}
                  >
                    {selectedProduct.inStock === false ? 'Sold out' : 'Add to bag'}
                  </button>
                </div>
              </section>
            </div>
        )}

        {cartOpen && (
            <div className="overlay" onClick={() => setCartOpen(false)}>
              <aside
                  className="cart-panel"
                  role="dialog"
                  aria-modal="true"
                  aria-label="Shopping bag"
                  onClick={(event) => event.stopPropagation()}
              >
                <div className="cart-heading">
                  <div>
                    <p className="eyebrow">YOUR SELECTION</p>
                    <h2>Your shopping bag ({cartCount})</h2>
                  </div>
                  <button
                      className="close-button"
                      onClick={() => setCartOpen(false)}
                      aria-label="Close shopping bag"
                  >
                    ×
                  </button>
                </div>

                {cart.length === 0 ? (
                    <div className="empty-cart">
                      <p>Your bag is waiting for something special.</p>
                      <button className="primary-button" onClick={() => setCartOpen(false)}>
                        Continue shopping
                      </button>
                    </div>
                ) : (
                    <>
                      <div className="cart-items">
                        {cart.map((item) => (
                            <div className="cart-item" key={item.id}>
                              <img src={item.imageUrl} alt={item.name} />
                              <div className="cart-item-info">
                                <h3>{item.name}</h3>
                                <p>{money(item.price)}</p>
                                <div className="quantity-control">
                                  <button onClick={() => changeQuantity(item.id, -1)}>−</button>
                                  <span>{item.quantity}</span>
                                  <button onClick={() => changeQuantity(item.id, 1)}>+</button>
                                </div>

                                <button
                                    className="remove-button"
                                    onClick={() => removeFromCart(item.id)}
                                >
                                  Remove item
                                </button>
                              </div>
                              <strong>{money(Number(item.price) * item.quantity)}</strong>
                            </div>
                        ))}
                      </div>


                      <div className="cart-summary">
                        <div>
                          <span>Subtotal</span>
                          <strong>{money(cartTotal)}</strong>
                        </div>

                        <p>Enter your details to place your order.</p>

                        <button
                            className="primary-button checkout-button"
                            onClick={() => {
                              setCheckoutMessage('')
                              setCheckoutOpen(true)
                            }}
                        >
                          Checkout
                        </button>
                      </div>

                    </>
                )}

                {checkoutOpen && cart.length > 0 && (
                    <form className="checkout-form" onSubmit={placeOrder}>
                      <h3>Delivery details</h3>

                      <label>
                        Full name
                        <input
                            type="text"
                            value={customerName}
                            onChange={(event) => setCustomerName(event.target.value)}
                            required
                        />
                      </label>

                      <label>
                        Phone number
                        <input
                            type="tel"
                            value={phoneNumber}
                            onChange={(event) => setPhoneNumber(event.target.value)}
                            pattern="[0-9]{10}"
                            maxLength={10}
                            placeholder="10-digit phone number"
                            required
                        />
                      </label>

                      <label>
                        Delivery address
                        <textarea
                            value={deliveryAddress}
                            onChange={(event) => setDeliveryAddress(event.target.value)}
                            rows={3}
                            required
                        />
                      </label>

                      <button
                          className="primary-button checkout-button"
                          type="submit"
                          disabled={checkoutLoading}
                      >
                        {checkoutLoading ? 'Placing order...' : 'Place order'}
                      </button>

                      {checkoutMessage && <p role="alert">{checkoutMessage}</p>}
                    </form>
                )}

              </aside>
            </div>
        )}
      </div>
  )
}

export default App
