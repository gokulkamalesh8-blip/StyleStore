import React from 'react'
import { X, Ruler } from 'lucide-react'

export default function SizeGuideModal({ isOpen, onClose }) {
  if (!isOpen) return null

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto bg-black/80 backdrop-blur-md flex items-center justify-center p-4">
      <div className="bg-[#0b0b0e] rounded-3xl max-w-xl w-full p-6 sm:p-8 shadow-2xl relative border border-neutral-800 animate-in fade-in zoom-in-95 duration-200 text-neutral-100">
        {/* Header */}
        <div className="flex items-center justify-between pb-4 border-b border-neutral-800">
          <div className="flex items-center gap-2">
            <Ruler className="w-5 h-5 text-neutral-300" />
            <h3 className="font-serif text-xl font-bold text-white">
              Atelier Fit & Size Specifications
            </h3>
          </div>
          <button
            onClick={onClose}
            className="p-1 rounded-full text-neutral-400 hover:text-white hover:bg-neutral-900 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Measurement Table */}
        <div className="mt-5">
          <p className="text-xs font-mono text-neutral-400 mb-4 leading-relaxed">
            All garment dimensions are measured flat in <strong>Inches (in)</strong>. Designed with
            a tailored drape across shoulders with ergonomic chest freedom.
          </p>

          <div className="overflow-x-auto rounded-xl border border-neutral-800 bg-[#060608]">
            <table className="w-full text-left text-xs font-mono text-neutral-300">
              <thead className="bg-neutral-900/80 text-neutral-400 uppercase tracking-widest text-[10px] border-b border-neutral-800">
                <tr>
                  <th className="py-3 px-3">Size</th>
                  <th className="py-3 px-3">Chest</th>
                  <th className="py-3 px-3">Waist</th>
                  <th className="py-3 px-3">Hips</th>
                  <th className="py-3 px-3">Length</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-neutral-900">
                <tr className="hover:bg-neutral-900/40">
                  <td className="py-2.5 px-3 font-bold text-white">XS</td>
                  <td className="py-2.5 px-3">34 - 36"</td>
                  <td className="py-2.5 px-3">28 - 30"</td>
                  <td className="py-2.5 px-3">34 - 36"</td>
                  <td className="py-2.5 px-3">26.5"</td>
                </tr>
                <tr className="hover:bg-neutral-900/40">
                  <td className="py-2.5 px-3 font-bold text-white">S</td>
                  <td className="py-2.5 px-3">36 - 38"</td>
                  <td className="py-2.5 px-3">30 - 32"</td>
                  <td className="py-2.5 px-3">36 - 38"</td>
                  <td className="py-2.5 px-3">27.5"</td>
                </tr>
                <tr className="hover:bg-neutral-900/40 bg-neutral-900/20">
                  <td className="py-2.5 px-3 font-bold text-white">M (Benchmark)</td>
                  <td className="py-2.5 px-3">38 - 40"</td>
                  <td className="py-2.5 px-3">32 - 34"</td>
                  <td className="py-2.5 px-3">38 - 40"</td>
                  <td className="py-2.5 px-3">28.5"</td>
                </tr>
                <tr className="hover:bg-neutral-900/40">
                  <td className="py-2.5 px-3 font-bold text-white">L</td>
                  <td className="py-2.5 px-3">40 - 42"</td>
                  <td className="py-2.5 px-3">34 - 36"</td>
                  <td className="py-2.5 px-3">40 - 42"</td>
                  <td className="py-2.5 px-3">29.5"</td>
                </tr>
                <tr className="hover:bg-neutral-900/40">
                  <td className="py-2.5 px-3 font-bold text-white">XL</td>
                  <td className="py-2.5 px-3">42 - 44"</td>
                  <td className="py-2.5 px-3">36 - 38"</td>
                  <td className="py-2.5 px-3">42 - 44"</td>
                  <td className="py-2.5 px-3">30.5"</td>
                </tr>
                <tr className="hover:bg-neutral-900/40">
                  <td className="py-2.5 px-3 font-bold text-white">XXL</td>
                  <td className="py-2.5 px-3">44 - 46"</td>
                  <td className="py-2.5 px-3">38 - 40"</td>
                  <td className="py-2.5 px-3">44 - 46"</td>
                  <td className="py-2.5 px-3">31.5"</td>
                </tr>
              </tbody>
            </table>
          </div>

          <div className="mt-4 p-3 bg-neutral-900/60 rounded-xl border border-neutral-800 text-[11px] font-mono text-neutral-400 space-y-1">
            <p>
              • <strong>Male Model Reference:</strong> Height 6'2" (188cm), Chest 39", wearing Size
              M.
            </p>
            <p>
              • <strong>Female Model Reference:</strong> Height 5'10" (178cm), Bust 34", wearing
              Size S.
            </p>
            <p>
              • <strong>Fit Philosophy:</strong> Cut with subtle taper at waist; choose true to size
              for signature aesthetic.
            </p>
          </div>
        </div>

        <div className="mt-6 text-right">
          <button
            onClick={onClose}
            className="px-6 py-2 bg-white text-black rounded-full font-mono text-xs uppercase tracking-widest font-bold hover:bg-neutral-200 transition-colors"
          >
            Close Guide
          </button>
        </div>
      </div>
    </div>
  )
}
