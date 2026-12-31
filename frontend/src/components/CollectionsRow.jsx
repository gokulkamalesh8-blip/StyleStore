import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { Sparkles, ArrowRight } from 'lucide-react'
import { api } from '../lib/api'

export default function CollectionsRow() {
  const { data: collections = [], isLoading } = useQuery({
    queryKey: ['collections'],
    queryFn: () => api('/api/collections'),
  })

  if (isLoading || collections.length === 0) return null

  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
      <div className="flex items-center justify-between mb-6">
        <div className="flex items-center gap-2">
          <Sparkles className="w-5 h-5 text-amber-400" />
          <h2 className="text-2xl font-serif text-[#f5f0e8]">Curated Collections</h2>
        </div>
      </div>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
        {collections.map(c => (
          <Link
            key={c.id}
            to={`/collections/${c.slug}`}
            className="group relative overflow-hidden rounded-2xl border border-white/10 bg-[#0d1426] p-6 transition hover:border-amber-400/40"
          >
            {c.imageUrl && (
              <img
                src={c.imageUrl}
                alt={c.name}
                loading="lazy"
                className="mb-4 h-44 w-full rounded-xl object-cover transition duration-300 group-hover:scale-105"
              />
            )}
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-medium text-[#f5f0e8]">{c.name}</h3>
              <ArrowRight className="w-4 h-4 text-amber-400 transition-transform group-hover:translate-x-1" />
            </div>
            {c.description && (
              <p className="mt-1 text-sm text-slate-400 line-clamp-2">{c.description}</p>
            )}
          </Link>
        ))}
      </div>
    </section>
  )
}
