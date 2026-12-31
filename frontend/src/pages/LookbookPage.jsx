import { Link } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'
import FieldhouseShowcase from '../components/FieldhouseShowcase'

export default function LookbookPage({ products = [], onOpenCart, onSelectProduct }) {
  return (
    <div className="min-h-screen bg-[#fffdf6] text-[#1d1a16]">
      <div className="px-6 py-2 bg-[#f5efe2] border-b border-[#1d1a16]/10 flex items-center justify-between text-xs">
        <Link
          to="/"
          className="inline-flex items-center gap-1.5 font-medium text-[#1d1a16] hover:underline"
        >
          <ArrowLeft className="w-3.5 h-3.5" /> Back to StyleStore
        </Link>
        <span className="uppercase tracking-widest text-[#94591a] font-semibold">
          Editorial Lookbook
        </span>
      </div>

      <FieldhouseShowcase
        products={products}
        onOpenCart={onOpenCart}
        onSelectProduct={onSelectProduct}
        fullHeight
      />
    </div>
  )
}
