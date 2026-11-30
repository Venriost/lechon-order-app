import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../lib/api'
import { useFetch } from '../../lib/hooks'
import { fetchMyVerification } from '../../lib/verification'
import { money } from '../../lib/format'
import { Empty, ErrorBox, Loading, Pagination } from '../../components/ui'
import ProductImage from '../../components/ProductImage'
import ProductModal from './ProductModal'

const SORTS = {
  'name:asc': { label: 'Name, A to Z', sort: 'name', direction: 'asc' },
  'price:asc': { label: 'Price, low to high', sort: 'price', direction: 'asc' },
  'price:desc': { label: 'Price, high to low', sort: 'price', direction: 'desc' },
  'createdAt:desc': { label: 'Newest', sort: 'createdAt', direction: 'desc' },
}

export default function Menu() {
  const [categoryId, setCategoryId] = useState('')
  const [page, setPage] = useState(0)
  const [sortKey, setSortKey] = useState('name:asc')
  const [selected, setSelected] = useState(null)

  const categories = useFetch(() => api.get('/api/categories', { size: 100, sort: 'name', direction: 'asc' }), [])
  const verification = useFetch(fetchMyVerification, [])
  const { sort, direction } = SORTS[sortKey]
  const products = useFetch(
    () => api.get('/api/products', { categoryId, page, size: 12, sort, direction }),
    [categoryId, page, sortKey],
  )

  const status = verification.data?.current?.status
  const needsId = verification.data && status !== 'APPROVED'
  const cats = categories.data?.content || []

  const pickCategory = (id) => { setCategoryId(id); setPage(0) }

  return (
    <div>
      <section className="mb-8 rounded-3xl bg-leaf px-6 py-8 text-white sm:px-10">
        <h1 className="text-4xl text-gold sm:text-5xl">What are we celebrating?</h1>
        <p className="mt-2 max-w-xl text-white/90">
          Pick your dishes, choose a delivery date at least 2 days ahead, and pay on delivery or online.
        </p>
      </section>

      {needsId && (
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-gold-soft px-5 py-4" role="status">
          <p className="font-semibold">
            {status === 'PENDING' ? 'Your ID is under review. You can order once it is approved.'
              : status === 'REJECTED' ? 'Your ID was rejected. Submit it again to order.'
              : 'You need an approved ID before you can place an order.'}
          </p>
          <Link to="/verification" className="rounded-xl bg-ink px-4 py-2 text-sm font-bold text-white">
            {status === 'PENDING' ? 'View status' : 'Verify your ID'}
          </Link>
        </div>
      )}

      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div className="flex max-w-full gap-2 overflow-x-auto pb-1" role="group" aria-label="Categories">
          <Chip active={categoryId === ''} onClick={() => pickCategory('')}>All</Chip>
          {cats.map((c) => (
            <Chip key={c.id} active={categoryId === c.id} onClick={() => pickCategory(c.id)}>{c.name}</Chip>
          ))}
        </div>
        <label className="flex items-center gap-2 text-sm font-bold">
          Sort by
          <select
            value={sortKey}
            onChange={(e) => { setSortKey(e.target.value); setPage(0) }}
            className="rounded-xl border-2 border-line bg-white px-3 py-2 font-normal"
          >
            {Object.entries(SORTS).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
          </select>
        </label>
      </div>

      <ErrorBox error={categories.error} onRetry={categories.reload} className="mb-4" />
      {products.loading && !products.data ? <Loading label="Loading the menu" /> : null}
      <ErrorBox error={products.error} onRetry={products.reload} />

      {products.data && products.data.content.length === 0 && (
        <Empty title="Nothing on the menu here yet">
          {categoryId ? 'This category has no available products. Try another one.' : 'No products are available right now. Check back soon.'}
        </Empty>
      )}

      {products.data && products.data.content.length > 0 && (
        <ul className={`grid gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 ${products.loading ? 'opacity-60' : ''}`}>
          {products.data.content.map((p) => (
            <li key={p.id}>
              <button
                onClick={() => setSelected(p)}
                className="group flex h-full w-full flex-col overflow-hidden rounded-2xl border border-line bg-white text-left transition-shadow hover:shadow-lg"
              >
                <ProductImage product={p} className="aspect-[16/9] w-full sm:aspect-[4/3]" />
                <span className="flex flex-1 flex-col gap-1 p-4">
                  <span className="text-xs font-bold text-muted">{p.categoryName}</span>
                  <span className="text-lg font-bold leading-snug">{p.name}</span>
                  {p.description && <span className="line-clamp-2 text-sm text-muted">{p.description}</span>}
                  <span className="mt-auto pt-3 font-display text-xl text-lacquer">
                    {p.price != null ? money(p.price) : 'Choose an option'}
                  </span>
                </span>
              </button>
            </li>
          ))}
        </ul>
      )}

      {products.data && (
        <Pagination page={products.data.page} totalPages={products.data.totalPages} totalElements={products.data.totalElements} onPage={setPage} />
      )}

      <ProductModal product={selected} categories={cats} onClose={() => setSelected(null)} />
    </div>
  )
}

function Chip({ active, onClick, children }) {
  return (
    <button
      onClick={onClick}
      aria-pressed={active}
      className={`whitespace-nowrap rounded-full border-2 px-4 py-1.5 text-sm font-bold transition-colors ${
        active ? 'border-lacquer bg-lacquer text-white' : 'border-line bg-white hover:border-ink/40'
      }`}
    >
      {children}
    </button>
  )
}
