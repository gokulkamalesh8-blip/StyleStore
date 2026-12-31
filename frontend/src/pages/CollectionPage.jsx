import { useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ArrowLeft } from 'lucide-react'
import { api } from '../lib/api'
import ProductCard from '../components/ProductCard'

export default function CollectionPage() {
  const { slug } = useParams()
  const [page, setPage] = useState(0)

  const { data, isLoading, isError } = useQuery({
    queryKey: ['collectionProducts', slug, page],
    queryFn: () => api(`/api/collections/${slug}/products?page=${page}&size=12`),
  })

  const products = data?.content || []
  const totalPages = data?.totalPages || 0

  return (
    <div className="min-h-screen bg-[#0a0f1e] text-[#f5f0e8] px-4 sm:px-6 lg:px-8 py-10 max-w-7xl mx-auto">
      <Link
        to="/"
        className="inline-flex items-center gap-2 text-sm text-amber-400 hover:underline mb-6"
      >
        <ArrowLeft className="w-4 h-4" /> Back to Store
      </Link>

      <h1 className="text-3xl font-serif capitalize mb-8">{slug?.replace(/-/g, ' ')}</h1>

      {isLoading ? (
        <p className="text-slate-400">Loading collection...</p>
      ) : isError ? (
        <p className="text-rose-400">Collection not found or currently inactive.</p>
      ) : products.length === 0 ? (
        <p className="text-slate-400">No products in this collection yet.</p>
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {products.map(product => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>

          {totalPages > 1 && (
            <div className="flex justify-center gap-3 mt-10">
              <button
                disabled={page === 0}
                onClick={() => setPage(p => Math.max(0, p - 1))}
                className="px-4 py-2 rounded-lg border border-white/10 disabled:opacity-40"
              >
                Previous
              </button>
              <span className="px-4 py-2 text-sm text-slate-400">
                Page {page + 1} of {totalPages}
              </span>
              <button
                disabled={page + 1 >= totalPages}
                onClick={() => setPage(p => p + 1)}
                className="px-4 py-2 rounded-lg border border-white/10 disabled:opacity-40"
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  )
}
