import React, { useState, useEffect } from 'react'
import {
  X,
  Store,
  DollarSign,
  Package,
  ShoppingBag,
  TrendingUp,
  Percent,
  CheckCircle,
  Plus,
  Edit2,
  RotateCcw,
  RefreshCw,
  ShieldCheck,
  AlertCircle,
} from 'lucide-react'
import { api } from '../lib/api'

export default function SellerDashboardModal({ isOpen, onClose }) {
  const [activeTab, setActiveTab] = useState('overview') // 'overview' | 'products' | 'orders' | 'returns' | 'add-product'
  const [analytics, setAnalytics] = useState(null)
  const [products, setProducts] = useState([])
  const [orders, setOrders] = useState([])
  const [returns, setReturns] = useState([])
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(false)
  const [statusMessage, setStatusMessage] = useState('')

  // Add Product form state
  const [newProduct, setNewProduct] = useState({
    name: '',
    brand: '',
    description: '',
    price: '',
    stock: 50,
    imageUrl: '',
    categoryId: 1,
    sizes: ['M', 'L', 'XL'],
    colors: ['Obsidian Black'],
  })

  // Quick edit price & stock modal state
  const [editProduct, setEditProduct] = useState(null)

  useEffect(() => {
    if (isOpen) {
      loadSellerData()
    }
  }, [isOpen])

  if (!isOpen) return null

  const loadSellerData = async () => {
    setLoading(true)
    try {
      const [anData, prodData, ordData, retData, profData] = await Promise.allSettled([
        api('/api/seller/analytics').catch(() => null),
        api('/api/seller/products').catch(() => []),
        api('/api/seller/orders').catch(() => []),
        api('/api/seller/returns').catch(() => []),
        api('/api/seller/profile').catch(() => null),
      ])

      if (anData.value) setAnalytics(anData.value)
      if (prodData.value) setProducts(Array.isArray(prodData.value) ? prodData.value : [])
      if (ordData.value) setOrders(Array.isArray(ordData.value) ? ordData.value : [])
      if (retData.value) setReturns(Array.isArray(retData.value) ? retData.value : [])
      if (profData.value) setProfile(profData.value)
    } finally {
      setLoading(false)
    }
  }

  const handleAddProduct = async e => {
    e.preventDefault()
    try {
      await api('/api/seller/products', {
        method: 'POST',
        body: {
          ...newProduct,
          price: parseFloat(newProduct.price),
          stock: parseInt(newProduct.stock, 10),
        },
      })
      setStatusMessage('✓ Product added successfully to Atelier catalog.')
      setNewProduct({
        name: '',
        brand: '',
        description: '',
        price: '',
        stock: 50,
        imageUrl: '',
        categoryId: 1,
        sizes: ['M', 'L', 'XL'],
        colors: ['Obsidian Black'],
      })
      setActiveTab('products')
      loadSellerData()
    } catch (err) {
      alert(`Could not add product: ${err.message}`)
    }
    setTimeout(() => setStatusMessage(''), 4000)
  }

  const handleUpdatePriceStock = async e => {
    e.preventDefault()
    if (!editProduct) return
    try {
      await api(`/api/seller/products/${editProduct.id}`, {
        method: 'PATCH',
        body: {
          price: parseFloat(editProduct.price),
          stock: parseInt(editProduct.totalStock, 10),
        },
      })
      setStatusMessage(`✓ Updated price & inventory for ${editProduct.name}`)
      setEditProduct(null)
      loadSellerData()
    } catch (err) {
      alert(`Update failed: ${err.message}`)
    }
    setTimeout(() => setStatusMessage(''), 4000)
  }

  // Calculated commission demo: Selling Price ₹1,000 -> 10% commission ₹100 -> Seller ₹900
  const grossSales = analytics?.grossSales || 18500
  const commission = analytics?.marketplaceCommission || grossSales * 0.1
  const netEarnings = analytics?.netEarnings || grossSales - commission

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto bg-black/85 backdrop-blur-md flex items-center justify-center p-3 sm:p-6 animate-in fade-in duration-200">
      <div className="bg-[#0a0a0d] rounded-3xl max-w-5xl w-full shadow-2xl relative border border-neutral-800 overflow-hidden my-auto max-h-[95vh] flex flex-col text-neutral-100">
        {/* Header */}
        <div className="p-6 border-b border-neutral-900 flex items-center justify-between bg-[#060608]">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-xl bg-purple-950/60 border border-purple-800 text-purple-300">
              <Store className="w-5 h-5" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-[10px] font-mono tracking-[0.25em] uppercase text-neutral-500">
                  Merchant Portal
                </span>
                <span className="px-2 py-0.5 rounded-full text-[9px] font-mono bg-emerald-950 text-emerald-400 border border-emerald-800">
                  Verified Seller
                </span>
              </div>
              <h2 className="font-serif text-xl sm:text-2xl font-bold text-white">
                {profile?.storeName || 'Atelier Brand Partner'}
              </h2>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-1 rounded-full text-neutral-400 hover:text-white hover:bg-neutral-900 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Status Toast */}
        {statusMessage && (
          <div className="px-6 py-2 bg-emerald-950/80 border-b border-emerald-800 text-emerald-300 text-xs font-mono">
            {statusMessage}
          </div>
        )}

        {/* Content Body */}
        <div className="p-6 overflow-y-auto flex-1 space-y-6">
          {/* Executive Metrics: Sales, Commission & Net Earnings */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="p-4 rounded-2xl bg-[#060608] border border-neutral-900">
              <span className="text-[10px] font-mono tracking-widest uppercase text-neutral-500 block mb-1">
                Gross Sales
              </span>
              <p className="font-mono text-xl sm:text-2xl font-bold text-white">
                ₹{Number(grossSales).toLocaleString('en-IN')}
              </p>
              <span className="text-[10px] font-mono text-neutral-400 mt-1 block">
                Total client orders
              </span>
            </div>

            <div className="p-4 rounded-2xl bg-[#060608] border border-neutral-900">
              <span className="text-[10px] font-mono tracking-widest uppercase text-neutral-500 block mb-1">
                StyleStore Fee (10%)
              </span>
              <p className="font-mono text-xl sm:text-2xl font-bold text-purple-400">
                -₹{Number(commission).toLocaleString('en-IN')}
              </p>
              <span className="text-[10px] font-mono text-neutral-500 mt-1 block">
                Platform commission
              </span>
            </div>

            <div className="p-4 rounded-2xl bg-[#060608] border border-neutral-900">
              <span className="text-[10px] font-mono tracking-widest uppercase text-neutral-500 block mb-1">
                Net Seller Earnings
              </span>
              <p className="font-mono text-xl sm:text-2xl font-bold text-emerald-400">
                ₹{Number(netEarnings).toLocaleString('en-IN')}
              </p>
              <span className="text-[10px] font-mono text-emerald-500 mt-1 block">
                Ready for disbursement
              </span>
            </div>

            <div className="p-4 rounded-2xl bg-[#060608] border border-neutral-900">
              <span className="text-[10px] font-mono tracking-widest uppercase text-neutral-500 block mb-1">
                Catalog & Returns
              </span>
              <p className="font-mono text-xl sm:text-2xl font-bold text-white">
                {products.length} Items
              </p>
              <span className="text-[10px] font-mono text-amber-400 mt-1 block">
                {returns.length} return cases
              </span>
            </div>
          </div>

          {/* Navigation Tabs */}
          <div className="flex border-b border-neutral-900 gap-6 text-xs font-mono tracking-widest uppercase overflow-x-auto pb-1">
            <button
              onClick={() => setActiveTab('overview')}
              className={`pb-2.5 transition-colors whitespace-nowrap ${
                activeTab === 'overview'
                  ? 'border-b-2 border-white text-white font-bold'
                  : 'text-neutral-500 hover:text-neutral-300'
              }`}
            >
              Recent Orders ({orders.length})
            </button>
            <button
              onClick={() => setActiveTab('products')}
              className={`pb-2.5 transition-colors whitespace-nowrap ${
                activeTab === 'products'
                  ? 'border-b-2 border-white text-white font-bold'
                  : 'text-neutral-500 hover:text-neutral-300'
              }`}
            >
              Store Catalog ({products.length})
            </button>
            <button
              onClick={() => setActiveTab('add-product')}
              className={`pb-2.5 transition-colors whitespace-nowrap flex items-center gap-1 ${
                activeTab === 'add-product'
                  ? 'border-b-2 border-purple-400 text-purple-300 font-bold'
                  : 'text-neutral-500 hover:text-neutral-300'
              }`}
            >
              <Plus className="w-3.5 h-3.5" /> Add New Creation
            </button>
            <button
              onClick={() => setActiveTab('returns')}
              className={`pb-2.5 transition-colors whitespace-nowrap ${
                activeTab === 'returns'
                  ? 'border-b-2 border-white text-white font-bold'
                  : 'text-neutral-500 hover:text-neutral-300'
              }`}
            >
              Returns & Exchanges ({returns.length})
            </button>
          </div>

          {/* TAB 1: ORDERS & COMMISSION BREAKDOWN */}
          {activeTab === 'overview' && (
            <div className="overflow-x-auto rounded-2xl border border-neutral-900 bg-[#060608]">
              {orders.length === 0 ? (
                <div className="p-8 text-center text-neutral-500 font-mono text-xs">
                  No orders placed for your brand catalog yet.
                </div>
              ) : (
                <table className="w-full text-left text-xs font-mono text-neutral-300">
                  <thead className="bg-neutral-900/80 text-neutral-500 uppercase tracking-widest text-[10px] border-b border-neutral-900">
                    <tr>
                      <th className="py-3 px-4">Order Item</th>
                      <th className="py-3 px-4">Selling Price</th>
                      <th className="py-3 px-4">Platform Fee (10%)</th>
                      <th className="py-3 px-4">Your Net Earnings</th>
                      <th className="py-3 px-4">Order Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-neutral-900">
                    {orders.map(o => (
                      <tr key={o.orderItemId} className="hover:bg-neutral-900/40">
                        <td className="py-3.5 px-4 flex items-center gap-3">
                          {o.productImage && (
                            <img
                              src={o.productImage}
                              alt=""
                              className="w-10 h-12 object-cover rounded bg-neutral-900"
                            />
                          )}
                          <div>
                            <p className="font-serif font-bold text-white text-xs">
                              {o.productName}
                            </p>
                            <p className="text-[10px] text-neutral-500">
                              Size: {o.size} · Color: {o.color} · Qty: {o.quantity}
                            </p>
                          </div>
                        </td>
                        <td className="py-3.5 px-4 font-bold text-white">
                          ₹{Number(o.itemTotal).toLocaleString('en-IN')}
                        </td>
                        <td className="py-3.5 px-4 text-purple-400">
                          -₹{Number(o.marketplaceCommission).toLocaleString('en-IN')}
                        </td>
                        <td className="py-3.5 px-4 font-bold text-emerald-400">
                          ₹{Number(o.sellerEarnings).toLocaleString('en-IN')}
                        </td>
                        <td className="py-3.5 px-4">
                          <span className="px-2 py-0.5 rounded text-[10px] bg-neutral-900 border border-neutral-800 text-neutral-300">
                            {o.orderStatus}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          )}

          {/* TAB 2: STORE CATALOG (MANAGE PRICES & STOCK) */}
          {activeTab === 'products' && (
            <div className="overflow-x-auto rounded-2xl border border-neutral-900 bg-[#060608]">
              {products.length === 0 ? (
                <div className="p-8 text-center text-neutral-500 font-mono text-xs">
                  No garments published under your seller account yet.
                </div>
              ) : (
                <table className="w-full text-left text-xs font-mono text-neutral-300">
                  <thead className="bg-neutral-900/80 text-neutral-500 uppercase tracking-widest text-[10px] border-b border-neutral-900">
                    <tr>
                      <th className="py-3 px-4">Garment</th>
                      <th className="py-3 px-4">Category</th>
                      <th className="py-3 px-4">Unit Price</th>
                      <th className="py-3 px-4">Inventory Stock</th>
                      <th className="py-3 px-4">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-neutral-900">
                    {products.map(p => (
                      <tr key={p.id} className="hover:bg-neutral-900/40">
                        <td className="py-3 px-4 flex items-center gap-3">
                          <img
                            src={p.imageUrl}
                            alt=""
                            className="w-10 h-12 object-cover rounded bg-neutral-900"
                          />
                          <div>
                            <p className="font-serif font-bold text-white text-xs">{p.name}</p>
                            <p className="text-[10px] text-neutral-500">
                              Sizes: {p.availableSizes?.join(', ')}
                            </p>
                          </div>
                        </td>
                        <td className="py-3 px-4">{p.categoryName}</td>
                        <td className="py-3 px-4 font-bold text-white">
                          ₹{Number(p.price).toLocaleString('en-IN')}
                        </td>
                        <td className="py-3 px-4 font-bold text-neutral-200">
                          {p.totalStock} units
                        </td>
                        <td className="py-3 px-4">
                          <button
                            onClick={() => setEditProduct({ ...p })}
                            className="px-2.5 py-1 bg-neutral-900 hover:bg-white hover:text-black text-neutral-300 border border-neutral-700 rounded-lg text-[10px] font-mono transition-colors flex items-center gap-1"
                          >
                            <Edit2 className="w-3 h-3" /> Quick Edit
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          )}

          {/* TAB 3: ADD NEW PRODUCT FORM */}
          {activeTab === 'add-product' && (
            <div className="p-6 rounded-2xl border border-neutral-900 bg-[#060608] max-w-2xl mx-auto space-y-4">
              <h3 className="font-serif text-lg font-bold text-white border-b border-neutral-800 pb-2">
                List New Luxury Creation
              </h3>

              <form onSubmit={handleAddProduct} className="space-y-4 text-xs font-mono">
                <div className="grid grid-cols-2 gap-4">
                  <div className="space-y-1">
                    <label className="text-neutral-400 uppercase text-[10px]">Product Name</label>
                    <input
                      type="text"
                      required
                      placeholder="e.g. Silk Velvet Evening Shirt"
                      value={newProduct.name}
                      onChange={e => setNewProduct({ ...newProduct, name: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-lg text-white focus:outline-none focus:border-purple-500"
                    />
                  </div>

                  <div className="space-y-1">
                    <label className="text-neutral-400 uppercase text-[10px]">Brand Label</label>
                    <input
                      type="text"
                      placeholder="e.g. Atelier Obsidian"
                      value={newProduct.brand}
                      onChange={e => setNewProduct({ ...newProduct, brand: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-lg text-white focus:outline-none focus:border-purple-500"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-4">
                  <div className="space-y-1">
                    <label className="text-neutral-400 uppercase text-[10px]">
                      Retail Price (₹)
                    </label>
                    <input
                      type="number"
                      required
                      step="0.01"
                      placeholder="e.g. 2999.00"
                      value={newProduct.price}
                      onChange={e => setNewProduct({ ...newProduct, price: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-lg text-white focus:outline-none focus:border-purple-500"
                    />
                  </div>

                  <div className="space-y-1">
                    <label className="text-neutral-400 uppercase text-[10px]">
                      Initial Inventory Stock
                    </label>
                    <input
                      type="number"
                      required
                      min="1"
                      value={newProduct.stock}
                      onChange={e => setNewProduct({ ...newProduct, stock: e.target.value })}
                      className="w-full px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-lg text-white focus:outline-none focus:border-purple-500"
                    />
                  </div>
                </div>

                <div className="space-y-1">
                  <label className="text-neutral-400 uppercase text-[10px]">Image URL</label>
                  <input
                    type="url"
                    required
                    placeholder="https://images.unsplash.com/..."
                    value={newProduct.imageUrl}
                    onChange={e => setNewProduct({ ...newProduct, imageUrl: e.target.value })}
                    className="w-full px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-lg text-white focus:outline-none focus:border-purple-500"
                  />
                </div>

                <div className="space-y-1">
                  <label className="text-neutral-400 uppercase text-[10px]">
                    Description & Fabric Craft
                  </label>
                  <textarea
                    rows="3"
                    placeholder="Woven with pure Italian combed cotton and finished with horn buttons..."
                    value={newProduct.description}
                    onChange={e => setNewProduct({ ...newProduct, description: e.target.value })}
                    className="w-full px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-lg text-white focus:outline-none focus:border-purple-500"
                  />
                </div>

                <button
                  type="submit"
                  className="w-full py-3 bg-purple-600 hover:bg-purple-500 text-white font-bold uppercase tracking-wider rounded-xl transition-colors shadow-lg shadow-purple-900/30"
                >
                  Publish Creation to Marketplace
                </button>
              </form>
            </div>
          )}

          {/* TAB 4: SELLER RETURNS */}
          {activeTab === 'returns' && (
            <div className="overflow-x-auto rounded-2xl border border-neutral-900 bg-[#060608]">
              {returns.length === 0 ? (
                <div className="p-8 text-center text-neutral-500 font-mono text-xs">
                  Zero return or exchange disputes reported for your merchandise.
                </div>
              ) : (
                <table className="w-full text-left text-xs font-mono text-neutral-300">
                  <thead className="bg-neutral-900/80 text-neutral-500 uppercase tracking-widest text-[10px] border-b border-neutral-900">
                    <tr>
                      <th className="py-3 px-4">Item & Case</th>
                      <th className="py-3 px-4">Resolution Type</th>
                      <th className="py-3 px-4">Customer Reason</th>
                      <th className="py-3 px-4">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-neutral-900">
                    {returns.map(r => (
                      <tr key={r.returnId} className="hover:bg-neutral-900/40">
                        <td className="py-3 px-4">
                          <p className="font-serif font-bold text-white">{r.productName}</p>
                          <p className="text-[10px] text-neutral-500">
                            Order #{r.orderId} · Qty: {r.quantity}
                          </p>
                        </td>
                        <td className="py-3 px-4">
                          <span className="px-2 py-0.5 rounded text-[10px] bg-purple-950/60 border border-purple-800 text-purple-300">
                            {r.requestType}
                          </span>
                        </td>
                        <td className="py-3 px-4 text-neutral-400 italic">"{r.reason}"</td>
                        <td className="py-3 px-4">
                          <span className="text-amber-400 text-[11px] font-bold">{r.status}</span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          )}
        </div>

        {/* Quick Edit Price & Stock Sub-Modal */}
        {editProduct && (
          <div className="fixed inset-0 z-60 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm">
            <div className="w-full max-w-sm bg-neutral-900 border border-neutral-800 rounded-2xl p-6 space-y-4">
              <div className="flex items-center justify-between border-b border-neutral-800 pb-2">
                <h4 className="font-serif text-sm font-bold text-white">Adjust Price & Stock</h4>
                <button
                  onClick={() => setEditProduct(null)}
                  className="text-neutral-400 hover:text-white"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <p className="text-xs text-neutral-400 font-mono line-clamp-1">{editProduct.name}</p>

              <form onSubmit={handleUpdatePriceStock} className="space-y-3 font-mono text-xs">
                <div>
                  <label className="text-[10px] text-neutral-400 block mb-1">
                    New Selling Price (₹)
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    required
                    value={editProduct.price}
                    onChange={e => setEditProduct({ ...editProduct, price: e.target.value })}
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-white"
                  />
                </div>

                <div>
                  <label className="text-[10px] text-neutral-400 block mb-1">
                    Total Stock Units
                  </label>
                  <input
                    type="number"
                    required
                    min="0"
                    value={editProduct.totalStock}
                    onChange={e => setEditProduct({ ...editProduct, totalStock: e.target.value })}
                    className="w-full px-3 py-2 bg-neutral-950 border border-neutral-800 rounded-lg text-white"
                  />
                </div>

                <button
                  type="submit"
                  className="w-full py-2.5 bg-white text-black font-bold uppercase tracking-wider rounded-lg text-xs"
                >
                  Save Modifications
                </button>
              </form>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
