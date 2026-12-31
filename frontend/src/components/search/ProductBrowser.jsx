// src/components/search/ProductBrowser.jsx
import { useState, useEffect, useRef } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Search, SlidersHorizontal, X, Check } from 'lucide-react'
import { api } from '../../lib/api'
import ProductCard from '../ProductCard'

export default function ProductBrowser({
  externalCategoryId = null,
  externalSearchTerm = '',
  onOpenProduct,
  onToggleWishlist,
  isWishlisted,
}) {
  // Query & filter states (lazily initialized from URL params)
  const initialParams =
    typeof window !== 'undefined'
      ? new URLSearchParams(window.location.search)
      : new URLSearchParams()
  const [q, setQ] = useState(() => initialParams.get('q') || '')
  const [categoryId, setCategoryId] = useState(() =>
    initialParams.get('categoryId') ? Number(initialParams.get('categoryId')) : null
  )
  const [selectedBrands, setSelectedBrands] = useState(() => initialParams.getAll('brand'))
  const [selectedSizes, setSelectedSizes] = useState(() => initialParams.getAll('size'))
  const [selectedColours, setSelectedColours] = useState(() => initialParams.getAll('colour'))
  const [minPrice, setMinPrice] = useState(() => initialParams.get('minPrice') || '')
  const [maxPrice, setMaxPrice] = useState(() => initialParams.get('maxPrice') || '')
  const [inStock, setInStock] = useState(() => initialParams.get('inStock') === 'true')
  const [minRating, setMinRating] = useState(() =>
    initialParams.get('minRating') ? Number(initialParams.get('minRating')) : null
  )
  const [sort, setSort] = useState(() => initialParams.get('sort') || 'relevance')
  const [page, setPage] = useState(1)

  useEffect(() => {
    let active = true
    Promise.resolve().then(() => {
      if (!active) return
      setCategoryId(externalCategoryId ?? null)
      setPage(1)
    })
    return () => {
      active = false
    }
  }, [externalCategoryId])

  useEffect(() => {
    if (externalSearchTerm === undefined) return
    let active = true
    Promise.resolve().then(() => {
      if (!active) return
      setQ(externalSearchTerm)
      setPage(1)
    })
    return () => {
      active = false
    }
  }, [externalSearchTerm])

  // Build search params for query key
  const buildSearchParams = () => {
    const params = new URLSearchParams()
    if (q) params.set('q', q)
    if (categoryId) params.set('categoryId', categoryId)
    selectedBrands.forEach(b => params.append('brand', b))
    selectedSizes.forEach(s => params.append('size', s))
    selectedColours.forEach(c => params.append('colour', c))
    if (minPrice) params.set('minPrice', minPrice)
    if (maxPrice) params.set('maxPrice', maxPrice)
    if (inStock) params.set('inStock', 'true')
    if (minRating) params.set('minRating', minRating)
    if (sort) params.set('sort', sort)
    params.set('page', page)
    params.set('pageSize', 24)
    return params.toString()
  }

  // TanStack Query for search results
  const {
    data: searchResult,
    isLoading: loading,
    isError,
  } = useQuery({
    queryKey: [
      'products-search',
      q,
      categoryId,
      selectedBrands,
      selectedSizes,
      selectedColours,
      minPrice,
      maxPrice,
      inStock,
      minRating,
      sort,
      page,
    ],
    queryFn: () => api(`/api/products/search?${buildSearchParams()}`, { auth: false }),
    keepPreviousData: true,
    staleTime: 1000 * 30, // 30 seconds
  })

  const products = searchResult?.items || []
  const total = searchResult?.total || 0
  const totalPages = searchResult?.pages || 1
  const facets = searchResult?.facets || null

  // Suggestions state
  const [suggestions, setSuggestions] = useState({ brands: [], products: [] })
  const [showSuggestions, setShowSuggestions] = useState(false)
  const searchInputRef = useRef(null)

  // Mobile filters panel toggle
  const [filtersOpen, setFiltersOpen] = useState(false)

  // Update URL params
  useEffect(() => {
    const params = new URLSearchParams()
    if (q) params.set('q', q)
    if (categoryId) params.set('categoryId', categoryId)
    selectedBrands.forEach(b => params.append('brand', b))
    selectedSizes.forEach(s => params.append('size', s))
    selectedColours.forEach(c => params.append('colour', c))
    if (minPrice) params.set('minPrice', minPrice)
    if (maxPrice) params.set('maxPrice', maxPrice)
    if (inStock) params.set('inStock', 'true')
    if (minRating) params.set('minRating', minRating)
    if (sort && sort !== 'relevance') params.set('sort', sort)

    const newUrl = params.toString()
      ? `${window.location.pathname}?${params.toString()}`
      : window.location.pathname
    window.history.replaceState({}, '', newUrl)
  }, [
    q,
    categoryId,
    selectedBrands,
    selectedSizes,
    selectedColours,
    minPrice,
    maxPrice,
    inStock,
    minRating,
    sort,
  ])

  // Autocomplete suggestions handler
  const handleSearchInput = async val => {
    setQ(val)
    setPage(1)
    if (val.trim().length >= 2) {
      try {
        const res = await api(`/api/products/search/suggest?q=${encodeURIComponent(val)}`, {
          auth: false,
        })
        setSuggestions(res || { brands: [], products: [] })
        setShowSuggestions(true)
      } catch {}
    } else {
      setShowSuggestions(false)
    }
  }

  const resetAllFilters = () => {
    setQ('')
    setCategoryId(null)
    setSelectedBrands([])
    setSelectedSizes([])
    setSelectedColours([])
    setMinPrice('')
    setMaxPrice('')
    setInStock(false)
    setMinRating(null)
    setSort('relevance')
    setPage(1)
  }

  const toggleItem = (list, setList, item) => {
    setPage(1)
    if (list.includes(item)) {
      setList(list.filter(x => x !== item))
    } else {
      setList([...list, item])
    }
  }

  const hasActiveFilters =
    q ||
    categoryId ||
    selectedBrands.length > 0 ||
    selectedSizes.length > 0 ||
    selectedColours.length > 0 ||
    minPrice ||
    maxPrice ||
    inStock ||
    minRating

  return (
    <div id="catalog" className="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-8">
      {/* Search Header Bar */}
      <div className="space-y-4">
        <div className="flex flex-col md:flex-row items-center gap-4 justify-between">
          <div>
            <p className="text-[10px] font-mono tracking-[0.3em] uppercase text-neutral-400">
              The StyleStore Vault
            </p>
            <h2 className="text-2xl sm:text-3xl font-serif text-white tracking-tight mt-0.5">
              Curated Fashion Archive
            </h2>
          </div>

          {/* Search Box with Suggestions Dropdown */}
          <div className="relative w-full md:w-96">
            <div className="relative">
              <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-neutral-500" />
              <input
                ref={searchInputRef}
                type="text"
                value={q}
                onChange={e => handleSearchInput(e.target.value)}
                onFocus={() => q.trim().length >= 2 && setShowSuggestions(true)}
                placeholder="Search by garment, brand, hue..."
                className="w-full pl-10 pr-10 py-2.5 bg-neutral-900 border border-neutral-800 rounded-full text-xs text-white placeholder-neutral-500 focus:outline-none focus:border-neutral-500 transition-colors"
              />
              {q && (
                <button
                  onClick={() => {
                    setQ('')
                    setShowSuggestions(false)
                    setPage(1)
                  }}
                  className="absolute right-3.5 top-1/2 -translate-y-1/2 text-neutral-500 hover:text-white"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              )}
            </div>

            {/* Suggestions Overlay */}
            {showSuggestions &&
              (suggestions.brands?.length > 0 || suggestions.products?.length > 0) && (
                <div
                  className="absolute left-0 right-0 top-full mt-2 bg-[#0e0e13] border border-neutral-800 rounded-2xl shadow-2xl p-3 z-30 space-y-3"
                  onMouseDown={e => e.preventDefault()}
                >
                  {suggestions.brands?.length > 0 && (
                    <div>
                      <p className="text-[9px] font-mono uppercase tracking-widest text-neutral-500 px-2 mb-1">
                        Maison Brands
                      </p>
                      <div className="flex flex-wrap gap-1.5 px-2">
                        {suggestions.brands.map(b => (
                          <button
                            key={b}
                            onClick={() => {
                              setSelectedBrands([b])
                              setShowSuggestions(false)
                            }}
                            className="px-2.5 py-1 bg-neutral-800/80 hover:bg-white hover:text-black text-white text-[10px] font-mono rounded-full transition-colors"
                          >
                            {b}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  {suggestions.products?.length > 0 && (
                    <div>
                      <p className="text-[9px] font-mono uppercase tracking-widest text-neutral-500 px-2 mb-1">
                        Creations
                      </p>
                      <div className="space-y-1">
                        {suggestions.products.map(p => (
                          <div
                            key={p.id}
                            onClick={() => {
                              if (onOpenProduct) onOpenProduct(p)
                              setShowSuggestions(false)
                            }}
                            className="flex items-center gap-3 p-2 rounded-lg hover:bg-neutral-800/60 cursor-pointer transition-colors"
                          >
                            {p.imageUrl && (
                              <img
                                src={p.imageUrl}
                                alt={p.name}
                                className="w-8 h-10 object-cover rounded border border-neutral-800"
                              />
                            )}
                            <div>
                              <p className="text-xs font-serif text-white line-clamp-1">{p.name}</p>
                              <p className="text-[10px] font-mono text-neutral-400">
                                {p.brand} · ₹{Number(p.price).toLocaleString('en-IN')}
                              </p>
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              )}
          </div>
        </div>

        {/* Department Pills */}
        <div className="flex items-center gap-2 overflow-x-auto scrollbar-none pb-2 pt-1">
          {[
            { id: null, label: 'All Departments' },
            { id: 1, label: "Men's Wear" },
            { id: 2, label: "Women's Wear" },
            { id: 3, label: 'Footwear' },
            { id: 4, label: 'Accessories' },
          ].map(cat => {
            const active = categoryId === cat.id
            return (
              <button
                key={cat.label}
                onClick={() => {
                  setCategoryId(cat.id)
                  setPage(1)
                }}
                className={`px-4 py-2 rounded-full text-xs font-mono uppercase tracking-wider whitespace-nowrap transition-all border ${
                  active
                    ? 'bg-white text-black border-white shadow-md'
                    : 'bg-neutral-900/60 text-neutral-400 border-neutral-800 hover:border-neutral-700 hover:text-white'
                }`}
              >
                {cat.label}
              </button>
            )
          })}

          <button
            onClick={() => setFiltersOpen(!filtersOpen)}
            className="md:hidden flex items-center gap-1.5 px-3 py-2 bg-neutral-900 border border-neutral-800 rounded-full text-xs font-mono text-neutral-300 ml-auto"
          >
            <SlidersHorizontal className="w-3.5 h-3.5" />
            Filters
          </button>
        </div>

        {/* Applied Filter Chips */}
        {hasActiveFilters && (
          <div className="flex flex-wrap items-center gap-2 pt-1">
            <span className="text-[10px] font-mono uppercase tracking-widest text-neutral-500 mr-1">
              Applied Filters:
            </span>

            {q && (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-1 bg-neutral-900 border border-neutral-700 rounded-full text-[11px] font-mono text-white">
                "{q}"
                <X
                  className="w-3 h-3 cursor-pointer text-neutral-400 hover:text-white"
                  onClick={() => setQ('')}
                />
              </span>
            )}

            {selectedBrands.map(b => (
              <span
                key={b}
                className="inline-flex items-center gap-1.5 px-2.5 py-1 bg-neutral-900 border border-neutral-700 rounded-full text-[11px] font-mono text-white"
              >
                Brand: {b}
                <X
                  className="w-3 h-3 cursor-pointer text-neutral-400 hover:text-white"
                  onClick={() => toggleItem(selectedBrands, setSelectedBrands, b)}
                />
              </span>
            ))}

            {selectedSizes.map(s => (
              <span
                key={s}
                className="inline-flex items-center gap-1.5 px-2.5 py-1 bg-neutral-900 border border-neutral-700 rounded-full text-[11px] font-mono text-white"
              >
                Size: {s}
                <X
                  className="w-3 h-3 cursor-pointer text-neutral-400 hover:text-white"
                  onClick={() => toggleItem(selectedSizes, setSelectedSizes, s)}
                />
              </span>
            ))}

            {selectedColours.map(c => (
              <span
                key={c}
                className="inline-flex items-center gap-1.5 px-2.5 py-1 bg-neutral-900 border border-neutral-700 rounded-full text-[11px] font-mono text-white"
              >
                Colour: {c}
                <X
                  className="w-3 h-3 cursor-pointer text-neutral-400 hover:text-white"
                  onClick={() => toggleItem(selectedColours, setSelectedColours, c)}
                />
              </span>
            ))}

            {inStock && (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-1 bg-neutral-900 border border-neutral-700 rounded-full text-[11px] font-mono text-white">
                In Stock Only
                <X
                  className="w-3 h-3 cursor-pointer text-neutral-400 hover:text-white"
                  onClick={() => setInStock(false)}
                />
              </span>
            )}

            {minRating && (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-1 bg-neutral-900 border border-neutral-700 rounded-full text-[11px] font-mono text-white">
                {minRating}★ & above
                <X
                  className="w-3 h-3 cursor-pointer text-neutral-400 hover:text-white"
                  onClick={() => setMinRating(null)}
                />
              </span>
            )}

            <button
              onClick={resetAllFilters}
              className="text-[10px] font-mono uppercase tracking-wider text-neutral-400 hover:text-white underline ml-2"
            >
              Reset All
            </button>
          </div>
        )}
      </div>

      {/* Main Content Layout: Sidebar Facets + Product Grid */}
      <div className="grid grid-cols-1 md:grid-cols-4 gap-8">
        {/* Facet Sidebar (Desktop & Mobile Drawer) */}
        <div
          className={`${
            filtersOpen ? 'fixed inset-0 z-50 bg-black/90 p-6 overflow-y-auto' : 'hidden md:block'
          } md:relative md:bg-transparent md:p-0 space-y-6`}
        >
          {filtersOpen && (
            <div className="flex items-center justify-between pb-4 border-b border-neutral-800 md:hidden">
              <h3 className="text-sm font-serif text-white">Filter Archive</h3>
              <button onClick={() => setFiltersOpen(false)} className="text-neutral-400">
                <X className="w-5 h-5" />
              </button>
            </div>
          )}

          {/* Brands Filter */}
          {facets?.brands && facets.brands.length > 0 && (
            <div className="space-y-2.5">
              <h4 className="text-[10px] font-mono uppercase tracking-[0.2em] text-neutral-400">
                Design Houses
              </h4>
              <div className="space-y-1.5">
                {facets.brands.map(b => {
                  const checked = selectedBrands.includes(b.value)
                  return (
                    <label
                      key={b.value}
                      className="flex items-center justify-between text-xs text-neutral-300 cursor-pointer hover:text-white group select-none"
                    >
                      <div className="flex items-center gap-2">
                        <div
                          className={`w-3.5 h-3.5 rounded border flex items-center justify-center transition-colors ${
                            checked
                              ? 'bg-white border-white text-black'
                              : 'border-neutral-700 bg-neutral-900'
                          }`}
                        >
                          {checked && <Check className="w-2.5 h-2.5 stroke-[3]" />}
                        </div>
                        <span className="font-serif">{b.value}</span>
                      </div>
                      <span className="font-mono text-[10px] text-neutral-500">({b.count})</span>
                      <input
                        type="checkbox"
                        className="hidden"
                        checked={checked}
                        onChange={() => toggleItem(selectedBrands, setSelectedBrands, b.value)}
                      />
                    </label>
                  )
                })}
              </div>
            </div>
          )}

          {/* Sizes Filter */}
          {facets?.sizes && facets.sizes.length > 0 && (
            <div className="space-y-2.5">
              <h4 className="text-[10px] font-mono uppercase tracking-[0.2em] text-neutral-400">
                Size
              </h4>
              <div className="flex flex-wrap gap-1.5">
                {facets.sizes.map(s => {
                  const active = selectedSizes.includes(s.value)
                  return (
                    <button
                      key={s.value}
                      onClick={() => toggleItem(selectedSizes, setSelectedSizes, s.value)}
                      className={`px-3 py-1.5 rounded-lg text-xs font-mono transition-colors border ${
                        active
                          ? 'bg-white text-black border-white'
                          : 'bg-neutral-900 border-neutral-800 text-neutral-400 hover:border-neutral-700 hover:text-white'
                      }`}
                    >
                      {s.value}
                    </button>
                  )
                })}
              </div>
            </div>
          )}

          {/* Colours Filter */}
          {facets?.colours && facets.colours.length > 0 && (
            <div className="space-y-2.5">
              <h4 className="text-[10px] font-mono uppercase tracking-[0.2em] text-neutral-400">
                Colour Hue
              </h4>
              <div className="flex flex-wrap gap-1.5">
                {facets.colours.map(c => {
                  const active = selectedColours.includes(c.value)
                  return (
                    <button
                      key={c.value}
                      onClick={() => toggleItem(selectedColours, setSelectedColours, c.value)}
                      className={`px-2.5 py-1 rounded-md text-[11px] font-mono transition-colors border ${
                        active
                          ? 'bg-white text-black border-white'
                          : 'bg-neutral-900 border-neutral-800 text-neutral-400 hover:border-neutral-700 hover:text-white'
                      }`}
                    >
                      {c.value}
                    </button>
                  )
                })}
              </div>
            </div>
          )}

          {/* Price Range Filter */}
          <div className="space-y-2.5">
            <h4 className="text-[10px] font-mono uppercase tracking-[0.2em] text-neutral-400">
              Price Range (₹)
            </h4>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="number"
                placeholder="Min ₹"
                value={minPrice}
                onChange={e => setMinPrice(e.target.value)}
                className="w-full px-2.5 py-1.5 bg-neutral-900 border border-neutral-800 rounded-lg text-xs text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-600"
              />
              <input
                type="number"
                placeholder="Max ₹"
                value={maxPrice}
                onChange={e => setMaxPrice(e.target.value)}
                className="w-full px-2.5 py-1.5 bg-neutral-900 border border-neutral-800 rounded-lg text-xs text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-600"
              />
            </div>
          </div>

          {/* Availability */}
          <div className="space-y-2 pt-2 border-t border-neutral-800/80">
            <label className="flex items-center gap-2.5 cursor-pointer text-xs font-mono text-neutral-300 hover:text-white select-none">
              <input
                type="checkbox"
                checked={inStock}
                onChange={e => setInStock(e.target.checked)}
                className="rounded bg-neutral-900 border-neutral-700 text-white"
              />
              <span>In-stock pieces only</span>
            </label>
          </div>

          {/* Rating */}
          <div className="space-y-2 pt-2 border-t border-neutral-800/80">
            <h4 className="text-[10px] font-mono uppercase tracking-[0.2em] text-neutral-400">
              Client Rating
            </h4>
            <div className="flex items-center gap-2">
              {[4, 3, 2].map(stars => (
                <button
                  key={stars}
                  onClick={() => setMinRating(minRating === stars ? null : stars)}
                  className={`flex items-center gap-1 px-2.5 py-1 rounded text-xs font-mono transition-colors border ${
                    minRating === stars
                      ? 'bg-amber-400 text-black border-amber-400 font-medium'
                      : 'bg-neutral-900 border-neutral-800 text-neutral-400 hover:text-white'
                  }`}
                >
                  <span>{stars}★</span>
                  <span className="text-[10px]">+</span>
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Product Grid Area */}
        <div className="md:col-span-3 space-y-6">
          {/* Sorting and Item Counter Header */}
          <div className="flex items-center justify-between pb-3 border-b border-neutral-800/80 text-xs font-mono text-neutral-400">
            <span>
              Showing <strong className="text-white">{products.length}</strong> of{' '}
              <strong className="text-white">{total}</strong> creations
            </span>

            <div className="flex items-center gap-2">
              <span className="text-[10px] uppercase tracking-wider text-neutral-500">Sort:</span>
              <select
                aria-label="Sort products"
                value={sort}
                onChange={e => {
                  setSort(e.target.value)
                  setPage(1)
                }}
                className="bg-neutral-900 border border-neutral-800 rounded-lg px-2.5 py-1.5 text-xs text-white focus:outline-none focus:border-neutral-600"
              >
                <option value="relevance">Relevance</option>
                <option value="featured">Featured</option>
                <option value="newest">Newest Arrivals</option>
                <option value="popularity">Most Popular</option>
                <option value="price_asc">Price: Low to High</option>
                <option value="price_desc">Price: High to Low</option>
                <option value="rating">Highest Rated</option>
              </select>
            </div>
          </div>

          {/* Loading Skeleton */}
          {loading && (
            <div className="grid grid-cols-2 lg:grid-cols-3 gap-5">
              {[...Array(6)].map((_, i) => (
                <div
                  key={i}
                  className="animate-pulse space-y-3 bg-neutral-900/40 p-3 rounded-xl border border-neutral-800"
                >
                  <div className="bg-neutral-800 aspect-[3/4] rounded-lg" />
                  <div className="h-4 bg-neutral-800 rounded w-3/4" />
                  <div className="h-3 bg-neutral-800 rounded w-1/2" />
                </div>
              ))}
            </div>
          )}

          {/* Error State */}
          {!loading && isError && (
            <div className="text-center py-16 border border-red-900/50 bg-red-950/20 rounded-2xl space-y-3">
              <p className="font-serif text-lg text-white">Unable to Load Catalog</p>
              <p className="text-xs text-neutral-300 font-mono max-w-sm mx-auto">
                The catalog service could not be reached. Please check that the API server is
                running and try again.
              </p>
            </div>
          )}

          {/* Empty State */}
          {!loading && !isError && products.length === 0 && (
            <div className="text-center py-24 border border-dashed border-neutral-800 rounded-2xl space-y-3">
              <p className="font-serif text-lg text-white">No Archive Matches</p>
              <p className="text-xs text-neutral-400 font-mono max-w-sm mx-auto">
                No garments in our collection matched your precise criteria. Adjust your filters or
                explore our complete catalog.
              </p>
              <button
                onClick={resetAllFilters}
                className="mt-3 px-5 py-2.5 bg-white text-black font-mono text-xs uppercase tracking-wider rounded-full hover:bg-neutral-200 transition-colors"
              >
                Reset All Filters
              </button>
            </div>
          )}

          {/* Product Grid */}
          {!loading && products.length > 0 && (
            <div className="grid grid-cols-2 lg:grid-cols-3 gap-5">
              {products.map(product => (
                <ProductCard
                  key={product.id}
                  product={product}
                  onSelectProduct={() => onOpenProduct && onOpenProduct(product)}
                  onToggleWishlist={() => onToggleWishlist && onToggleWishlist(product.id)}
                  isWishlisted={isWishlisted ? isWishlisted(product.id) : false}
                />
              ))}
            </div>
          )}

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-center gap-2 pt-6">
              {[...Array(totalPages)].map((_, idx) => {
                const pNum = idx + 1
                return (
                  <button
                    key={pNum}
                    onClick={() => {
                      setPage(pNum)
                      window.scrollTo({ top: 400, behavior: 'smooth' })
                    }}
                    className={`w-8 h-8 rounded-lg text-xs font-mono transition-colors ${
                      page === pNum
                        ? 'bg-white text-black font-bold'
                        : 'bg-neutral-900 border border-neutral-800 text-neutral-400 hover:text-white'
                    }`}
                  >
                    {pNum}
                  </button>
                )
              })}
            </div>
          )}

          {/* Recently Viewed Shelf */}
          {(() => {
            let recent
            try {
              recent = JSON.parse(localStorage.getItem('stylestore_recently_viewed') || '[]')
            } catch {
              recent = []
            }
            if (!Array.isArray(recent) || recent.length === 0) return null
            return (
              <div className="pt-8 mt-8 border-t border-neutral-800/80 space-y-3">
                <h3 className="text-xs font-mono uppercase tracking-[0.2em] text-neutral-400">
                  Recently Viewed
                </h3>
                <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
                  {recent.map(item => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => onOpenProduct && onOpenProduct(item)}
                      className="text-left p-2 rounded-xl bg-neutral-900/60 border border-neutral-800 hover:border-neutral-600 transition-colors"
                    >
                      <img
                        src={item.imageUrl}
                        alt={item.name}
                        loading="lazy"
                        decoding="async"
                        className="w-full aspect-[3/4] object-cover rounded-lg mb-2"
                      />
                      <p className="text-xs font-serif text-white truncate">{item.name}</p>
                      <p className="text-[10px] font-mono text-neutral-400">
                        ₹{Number(item.price).toLocaleString('en-IN')}
                      </p>
                    </button>
                  ))}
                </div>
              </div>
            )
          })()}
        </div>
      </div>
    </div>
  )
}
