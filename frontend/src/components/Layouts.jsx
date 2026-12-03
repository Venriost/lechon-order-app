import { Link, NavLink, Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useCart } from '../context/CartContext'
import Banderitas from './Banderitas'
import { Button, Loading } from './ui'

export const APP_NAME = import.meta.env.VITE_APP_NAME || 'Lechon Ordering'

export function RequireRole({ role }) {
  const { user, loading, isAdmin, isCustomer } = useAuth()
  const location = useLocation()
  if (loading) return <Loading label="Checking your session" />
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (role === 'ADMIN' && !isAdmin) return <Navigate to="/" replace />
  if (role === 'CUSTOMER' && !isCustomer) return <Navigate to="/admin" replace />
  return <Outlet />
}

const navCls = ({ isActive }) =>
  `whitespace-nowrap rounded-lg px-3 py-2 text-sm font-bold transition-colors ${
    isActive ? 'bg-gold text-ink' : 'text-ink hover:bg-leaf-soft'
  }`

export function CustomerLayout() {
  const { user, logout } = useAuth()
  const { count } = useCart()
  return (
    <div className="min-h-screen">
      <Banderitas />
      <header className="sticky top-0 z-30 border-b border-line bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3">
          <Link to="/" className="font-display text-2xl text-lacquer">{APP_NAME}</Link>
          <nav className="order-3 flex w-full gap-1 overflow-x-auto md:order-none md:w-auto md:flex-1" aria-label="Main">
            <NavLink to="/" end className={navCls}>Menu</NavLink>
            <NavLink to="/orders" className={navCls}>My orders</NavLink>
            <NavLink to="/addresses" className={navCls}>Addresses</NavLink>
            <NavLink to="/verification" className={navCls}>ID verification</NavLink>
            <NavLink to="/account" className={navCls}>Account</NavLink>
          </nav>
          <div className="ml-auto flex items-center gap-3">
            <Link
              to="/cart"
              className="relative inline-flex items-center gap-2 rounded-xl bg-lacquer px-4 py-2 text-sm font-bold text-white hover:bg-lacquer-dark"
            >
              Cart
              <span className="grid min-w-6 place-items-center rounded-full bg-gold px-1.5 text-xs font-bold text-ink">{count}</span>
            </Link>
            <span className="hidden text-sm text-muted lg:inline">{user?.firstName}</span>
            <Button variant="outline" size="sm" onClick={logout}>Log out</Button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-8">
        <Outlet />
      </main>
    </div>
  )
}

const adminNav = [
  ['/admin/orders', 'Orders'],
  ['/admin/verifications', 'ID verifications'],
  ['/admin/products', 'Products'],
  ['/admin/categories', 'Categories'],
  ['/admin/customers', 'Customers'],
  ['/admin/settings', 'Ordering limits'],
  ['/admin/account', 'Account'],
]

export function AdminLayout() {
  const { user, logout } = useAuth()
  return (
    <div className="min-h-screen lg:flex">
      <aside className="bg-leaf text-white lg:sticky lg:top-0 lg:h-screen lg:w-64 lg:shrink-0">
        <div className="flex items-center justify-between gap-3 px-4 py-4 lg:block">
          <div>
            <p className="font-display text-2xl text-gold">{APP_NAME}</p>
            <p className="text-sm text-white/80">Admin</p>
          </div>
          <div className="lg:mt-6">
            <p className="hidden truncate text-sm text-white/80 lg:block">{user?.email}</p>
            <button onClick={logout} className="mt-1 rounded-lg border border-white/40 px-3 py-1.5 text-sm font-bold hover:bg-white/10">
              Log out
            </button>
          </div>
        </div>
        <nav className="flex gap-1 overflow-x-auto px-3 pb-3 lg:flex-col lg:pb-0" aria-label="Admin">
          {adminNav.map(([to, label]) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                `whitespace-nowrap rounded-lg px-3 py-2 text-sm font-bold ${isActive ? 'bg-gold text-ink' : 'text-white hover:bg-white/10'}`
              }
            >
              {label}
            </NavLink>
          ))}
        </nav>
      </aside>
      <main className="min-w-0 flex-1 px-4 py-8 lg:px-10">
        <Outlet />
      </main>
    </div>
  )
}
