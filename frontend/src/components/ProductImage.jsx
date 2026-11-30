import { isImageUrl } from '../lib/format'

// The backend stores only an image reference string. If it is a URL we show it,
// otherwise we show the product's first letter on a gold tile.
export default function ProductImage({ product, className = '' }) {
  if (isImageUrl(product.imageReference)) {
    return <img src={product.imageReference} alt="" loading="lazy" className={`object-cover ${className}`} />
  }
  return (
    <div className={`grid place-items-center bg-gold-soft font-display text-5xl text-lacquer ${className}`} aria-hidden="true">
      {product.name?.[0]?.toUpperCase()}
    </div>
  )
}
