import { useEffect, useState } from 'react'
import { api } from '../../lib/api'
import { useCart } from '../../context/CartContext'
import { useToast } from '../../context/ToastContext'
import { useFetch } from '../../lib/hooks'
import { MAX_QTY_PER_ITEM, money } from '../../lib/format'
import { Button, ErrorBox, Loading, Modal } from '../../components/ui'
import ProductImage from '../../components/ProductImage'

export default function ProductModal({ product, categories, onClose }) {
  return (
    <Modal open={!!product} onClose={onClose} title={product?.name || ''} wide>
      {product && <Body product={product} categories={categories} onClose={onClose} />}
    </Modal>
  )
}

function Body({ product, categories, onClose }) {
  const cart = useCart()
  const toast = useToast()
  const { data, loading, error, reload } = useFetch(() => api.get(`/api/products/${product.id}`), [product.id])
  const [variantId, setVariantId] = useState('')
  const [qty, setQty] = useState(1)

  const variants = data?.variants || []
  const hasVariants = variants.length > 0

  useEffect(() => { if (hasVariants && !variantId) setVariantId(variants[0].id) }, [hasVariants, variants, variantId])

  const variant = variants.find((v) => v.id === variantId)
  // A variant without its own price uses the product price (see backend description).
  const unitPrice = hasVariants ? (variant?.price ?? data?.price) : data?.price
  const category = categories.find((c) => c.id === product.categoryId)
  const cap = category?.maxUnitsPerOrder
  const inCart = cart.unitsInCategory(product.categoryId)
  const overCap = cap != null && inCart + qty > cap
  const inLine = cart.lines.find((l) => l.key === `${product.id}:${variant?.id || ''}`)?.quantity || 0
  const overMax = inLine + qty > MAX_QTY_PER_ITEM
  const canAdd = !loading && !error && unitPrice != null && (!hasVariants || !!variant) && !overCap && !overMax

  const add = () => {
    cart.add({
      productId: product.id,
      variantId: variant?.id || null,
      name: product.name,
      variantName: variant?.name || null,
      unitPrice,
      categoryId: product.categoryId,
      categoryName: product.categoryName,
    }, qty)
    toast(`${product.name} added to your cart`)
    onClose()
  }

  return (
    <div className="grid gap-6 sm:grid-cols-2">
      <ProductImage product={product} className="aspect-[4/3] w-full rounded-2xl" />
      <div className="space-y-4">
        <p className="text-sm font-bold text-muted">{product.categoryName}</p>
        {product.description && <p>{product.description}</p>}
        {loading && <Loading label="Loading options" />}
        <ErrorBox error={error} onRetry={reload} />

        {hasVariants && (
          <fieldset>
            <legend className="mb-2 text-sm font-bold">Choose one</legend>
            <div className="space-y-2">
              {variants.map((v) => (
                <label key={v.id} className={`flex cursor-pointer items-center justify-between gap-3 rounded-xl border-2 px-3 py-2.5 ${variantId === v.id ? 'border-lacquer bg-[#F8DAD7]/40' : 'border-line'}`}>
                  <span className="flex items-center gap-2">
                    <input type="radio" name="variant" className="accent-lacquer" checked={variantId === v.id} onChange={() => setVariantId(v.id)} />
                    <span className="font-semibold">{v.name}</span>
                  </span>
                  <span>{money(v.price ?? data.price)}</span>
                </label>
              ))}
            </div>
          </fieldset>
        )}

        {data && !hasVariants && data.price == null && (
          <p className="rounded-xl bg-gold-soft px-3 py-2 text-sm font-semibold">This product has no price yet, so it cannot be ordered.</p>
        )}

        {!loading && !error && (
          <>
            <div className="flex items-center justify-between">
              <span className="font-display text-3xl text-lacquer">{money(unitPrice)}</span>
              <div className="flex items-center gap-2" role="group" aria-label="Quantity">
                <Button variant="outline" size="sm" aria-label="Decrease quantity" onClick={() => setQty((q) => Math.max(1, q - 1))} disabled={qty <= 1}>−</Button>
                <span className="w-8 text-center font-bold" aria-live="polite">{qty}</span>
                <Button variant="outline" size="sm" aria-label="Increase quantity" onClick={() => setQty((q) => q + 1)} disabled={inLine + qty >= MAX_QTY_PER_ITEM}>+</Button>
              </div>
            </div>
            {cap != null && (
              <p className={`text-sm ${overCap ? 'font-bold text-lacquer' : 'text-muted'}`}>
                {product.categoryName}: up to {cap} per order{inCart > 0 ? `. You already have ${inCart} in your cart.` : '.'}
              </p>
            )}
            {overMax && (
              <p className="text-sm font-bold text-lacquer">
                An order can have at most {MAX_QTY_PER_ITEM} of one item{inLine > 0 ? `. You already have ${inLine} in your cart.` : '.'}
              </p>
            )}
            <Button size="lg" className="w-full" disabled={!canAdd} onClick={add}>Add to cart</Button>
          </>
        )}
      </div>
    </div>
  )
}
