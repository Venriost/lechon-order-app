import { Link } from 'react-router-dom'
import { api } from '../../lib/api'
import { useCart } from '../../context/CartContext'
import { useFetch } from '../../lib/hooks'
import { MAX_QTY_PER_ITEM, money } from '../../lib/format'
import { Button, Card, Empty, PageHeader } from '../../components/ui'

export default function Cart() {
  const cart = useCart()
  const categories = useFetch(() => api.get('/api/categories', { size: 100 }), [])
  const caps = new Map((categories.data?.content || []).map((c) => [c.id, c]))

  if (cart.lines.length === 0) {
    return (
      <>
        <PageHeader title="Your cart" />
        <Empty title="Your cart is empty" action={<Link to="/" className="inline-block rounded-xl bg-lacquer px-5 py-2.5 font-bold text-white">Browse the menu</Link>}>
          Add dishes from the menu and they will show up here.
        </Empty>
      </>
    )
  }

  // Categories whose cart units are above the per-order cap. The server enforces this too.
  const overCap = [...new Set(cart.lines.map((l) => l.categoryId))]
    .map((id) => caps.get(id))
    .filter((c) => c?.maxUnitsPerOrder != null && cart.unitsInCategory(c.id) > c.maxUnitsPerOrder)

  return (
    <>
      <PageHeader title="Your cart">
        <Button variant="ghost" size="sm" onClick={cart.clear}>Empty cart</Button>
      </PageHeader>
      <div className="grid gap-6 lg:grid-cols-[1fr_22rem]">
        <ul className="space-y-3">
          {cart.lines.map((l) => {
            const cap = caps.get(l.categoryId)?.maxUnitsPerOrder
            const atCap = cap != null && cart.unitsInCategory(l.categoryId) >= cap
            return (
              <li key={l.key} className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-line bg-white p-4">
                <div className="min-w-0">
                  <p className="font-bold">{l.name}</p>
                  <p className="text-sm text-muted">{[l.categoryName, l.variantName].filter(Boolean).join(' · ')}</p>
                  <p className="mt-1 text-sm">{money(l.unitPrice)} each</p>
                </div>
                <div className="flex items-center gap-2" role="group" aria-label={`Quantity of ${l.name}`}>
                  <Button variant="outline" size="sm" aria-label="Decrease quantity" onClick={() => cart.setQuantity(l.key, l.quantity - 1)}>−</Button>
                  <span className="w-8 text-center font-bold">{l.quantity}</span>
                  <Button variant="outline" size="sm" aria-label="Increase quantity" disabled={atCap || l.quantity >= MAX_QTY_PER_ITEM} onClick={() => cart.setQuantity(l.key, l.quantity + 1)}>+</Button>
                  <Button variant="ghost" size="sm" onClick={() => cart.remove(l.key)}>Remove</Button>
                </div>
              </li>
            )
          })}
        </ul>

        <aside className="h-fit rounded-2xl border border-line bg-white p-5 lg:sticky lg:top-24">
          <h2 className="mb-3 text-xl">Order summary</h2>
          <dl className="space-y-2 text-sm">
            <div className="flex justify-between"><dt>Items</dt><dd>{cart.count}</dd></div>
            <div className="flex justify-between"><dt>Estimated items total</dt><dd className="font-bold">{money(cart.estimate)}</dd></div>
          </dl>
          <p className="mt-3 text-xs text-muted">
            This is an estimate from the prices you saw. The delivery fee and the final total are set by the server when you place the order.
          </p>
          {overCap.map((c) => (
            <p key={c.id} role="alert" className="mt-3 rounded-xl bg-[#F8DAD7] px-3 py-2 text-sm font-bold text-[#8A1812]">
              {c.name}: an order can have at most {c.maxUnitsPerOrder}. Remove {cart.unitsInCategory(c.id) - c.maxUnitsPerOrder} to continue.
            </p>
          ))}
          {overCap.length > 0
            ? <Button size="lg" className="mt-4 w-full" disabled>Continue to checkout</Button>
            : <Link to="/checkout" className="mt-4 block rounded-xl bg-lacquer px-6 py-3 text-center font-bold text-white hover:bg-lacquer-dark">Continue to checkout</Link>}
        </aside>
      </div>
    </>
  )
}
