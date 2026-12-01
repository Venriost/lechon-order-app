import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { useAuth } from './AuthContext'
import { MAX_QTY_PER_ITEM } from '../lib/format'

// The backend has no cart endpoint, so the cart lives in this browser only.
// Prices stored here are for display. The server recalculates everything when the order is placed.
const CartContext = createContext(null)

const keyFor = (userId) => `lechon.cart.${userId}`

function load(userId) {
  if (!userId) return []
  try {
    const raw = localStorage.getItem(keyFor(userId))
    const parsed = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed : []
  } catch { return [] }
}

export function CartProvider({ children }) {
  const { user } = useAuth()
  const userId = user?.id
  const [lines, setLines] = useState([])

  useEffect(() => { setLines(load(userId)) }, [userId])

  useEffect(() => {
    if (!userId) return
    try { localStorage.setItem(keyFor(userId), JSON.stringify(lines)) } catch { /* ignore */ }
  }, [lines, userId])

  const add = useCallback((line, quantity = 1) => {
    const key = `${line.productId}:${line.variantId || ''}`
    setLines((prev) => {
      const found = prev.find((l) => l.key === key)
      if (found) return prev.map((l) => (l.key === key ? { ...l, quantity: Math.min(MAX_QTY_PER_ITEM, l.quantity + quantity) } : l))
      return [...prev, { ...line, key, quantity: Math.min(MAX_QTY_PER_ITEM, quantity) }]
    })
  }, [])

  const setQuantity = useCallback((key, quantity) => {
    setLines((prev) => (quantity < 1
      ? prev.filter((l) => l.key !== key)
      : prev.map((l) => (l.key === key ? { ...l, quantity: Math.min(MAX_QTY_PER_ITEM, quantity) } : l))))
  }, [])

  const remove = useCallback((key) => setLines((prev) => prev.filter((l) => l.key !== key)), [])
  const clear = useCallback(() => setLines([]), [])

  const value = useMemo(() => ({
    lines,
    add, setQuantity, remove, clear,
    count: lines.reduce((n, l) => n + l.quantity, 0),
    unitsInCategory: (categoryId) => lines.filter((l) => l.categoryId === categoryId).reduce((n, l) => n + l.quantity, 0),
    estimate: lines.reduce((sum, l) => sum + Number(l.unitPrice || 0) * l.quantity, 0),
  }), [lines, add, setQuantity, remove, clear])

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>
}

export const useCart = () => useContext(CartContext)
