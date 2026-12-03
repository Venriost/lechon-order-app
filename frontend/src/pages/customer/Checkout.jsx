import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, newIdempotencyKey } from '../../lib/api'
import { useCart } from '../../context/CartContext'
import { useAction, useFetch } from '../../lib/hooks'
import { fetchMyVerification } from '../../lib/verification'
import { PAYMENT_METHOD_LABEL, earliestDeliveryDate, latestDeliveryDate, money } from '../../lib/format'
import AddressForm, { addressPayload, emptyAddress, validateAddress } from '../../components/AddressForm'
import { Button, Empty, ErrorBox, Field, Loading, PageHeader, inputCls } from '../../components/ui'

export default function Checkout() {
  const cart = useCart()
  const navigate = useNavigate()
  const { busy, error, run } = useAction()
  const addresses = useFetch(() => api.get('/api/addresses', { size: 100, sort: 'createdAt', direction: 'desc' }), [])
  const verification = useFetch(fetchMyVerification, [])
  const limits = useFetch(() => api.get('/api/settings'), [])
  const maxMonths = limits.data?.maxAdvanceMonths

  const [addressId, setAddressId] = useState('')   // '' = use the new address form
  const [newAddress, setNewAddress] = useState(emptyAddress)
  const [addrError, setAddrError] = useState('')
  const [date, setDate] = useState('')
  const [time, setTime] = useState('12:00')
  const [method, setMethod] = useState('CASH_ON_DELIVERY')
  // Reused for every attempt on this page, so a double click or a retry cannot create a second order.
  const [idempotencyKey] = useState(newIdempotencyKey)

  const saved = addresses.data?.content || []
  useEffect(() => {
    if (addresses.data && saved.length > 0 && addressId === '') setAddressId(saved[0].id)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [addresses.data])

  if (cart.lines.length === 0) {
    return (
      <>
        <PageHeader title="Checkout" />
        <Empty title="Nothing to check out" action={<Link to="/" className="inline-block rounded-xl bg-lacquer px-5 py-2.5 font-bold text-white">Browse the menu</Link>}>
          Add something to your cart first.
        </Empty>
      </>
    )
  }
  if (addresses.loading && !addresses.data) return <Loading label="Loading your addresses" />

  const status = verification.data?.current?.status
  const blockedById = verification.data && status !== 'APPROVED'
  const useNew = addressId === ''

  const place = () => {
    if (useNew) {
      const msg = validateAddress(newAddress)
      setAddrError(msg)
      if (msg) return
    }
    run(async () => {
      const body = {
        ...(useNew ? { newAddress: addressPayload(newAddress) } : { addressId }),
        deliveryDate: date,
        deliveryTime: time,
        paymentMethod: method,
        items: cart.lines.map((l) => ({ productId: l.productId, ...(l.variantId ? { variantId: l.variantId } : {}), quantity: l.quantity })),
      }
      const order = await api.post('/api/orders', body, { headers: { 'Idempotency-Key': idempotencyKey } })
      cart.clear()
      navigate(`/orders/${order.id}`, { replace: true, state: { placed: true } })
    })
  }

  return (
    <>
      <PageHeader title="Checkout" />
      {blockedById && (
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-gold-soft px-5 py-4" role="alert">
          <p className="font-semibold">
            {status === 'PENDING' ? 'Your ID is still under review. You can place the order once it is approved.'
              : status === 'REJECTED' ? 'Your ID was rejected. Submit it again before you order.'
              : 'Verify your ID before you place an order.'}
          </p>
          <Link to="/verification" className="rounded-xl bg-ink px-4 py-2 text-sm font-bold text-white">Go to ID verification</Link>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-[1fr_22rem]">
        <div className="space-y-6">
          <section className="rounded-2xl border border-line bg-white p-5">
            <h2 className="mb-3 text-xl">Delivery address</h2>
            <div className="space-y-2">
              {saved.map((a) => (
                <label key={a.id} className={`flex cursor-pointer gap-3 rounded-xl border-2 p-3 ${addressId === a.id ? 'border-lacquer bg-[#F8DAD7]/40' : 'border-line'}`}>
                  <input type="radio" name="address" className="mt-1 accent-lacquer" checked={addressId === a.id} onChange={() => setAddressId(a.id)} />
                  <span>
                    <span className="block font-bold">{a.label || 'Saved address'}</span>
                    <span className="block text-sm text-muted">{a.fullAddress}</span>
                  </span>
                </label>
              ))}
              <label className={`flex cursor-pointer gap-3 rounded-xl border-2 p-3 ${useNew ? 'border-lacquer bg-[#F8DAD7]/40' : 'border-line'}`}>
                <input type="radio" name="address" className="mt-1 accent-lacquer" checked={useNew} onChange={() => setAddressId('')} />
                <span className="font-bold">Use a new address</span>
              </label>
            </div>
            {useNew && (
              <div className="mt-4">
                <p className="mb-3 text-sm text-muted">The new address is saved to your account when the order is placed.</p>
                <AddressForm value={newAddress} onChange={setNewAddress} errors={error?.fieldErrors ? Object.fromEntries(Object.entries(error.fieldErrors).filter(([k]) => k.startsWith('newAddress.')).map(([k, v]) => [k.replace('newAddress.', ''), v])) : {}} />
                {addrError && <p role="alert" className="mt-2 text-sm font-bold text-lacquer">{addrError}</p>}
              </div>
            )}
          </section>

          <section className="rounded-2xl border border-line bg-white p-5">
            <h2 className="mb-3 text-xl">Delivery date and time</h2>
            <div className="grid gap-3 sm:grid-cols-2">
              <Field label="Date" hint={`Philippine time. From 2 days up to ${maxMonths ?? 3} ${maxMonths === 1 ? 'month' : 'months'} from now.`} error={error?.fieldErrors?.deliveryDate}>
                <input className={inputCls} type="date" min={earliestDeliveryDate()} max={maxMonths ? latestDeliveryDate(maxMonths) : undefined} value={date} onChange={(e) => setDate(e.target.value)} />
              </Field>
              <Field label="Time" error={error?.fieldErrors?.deliveryTime}>
                <input className={inputCls} type="time" value={time} onChange={(e) => setTime(e.target.value)} />
              </Field>
            </div>
          </section>

          <section className="rounded-2xl border border-line bg-white p-5">
            <h2 className="mb-3 text-xl">Payment</h2>
            <div className="space-y-2">
              {Object.entries(PAYMENT_METHOD_LABEL).map(([value, label]) => (
                <label key={value} className={`flex cursor-pointer gap-3 rounded-xl border-2 p-3 ${method === value ? 'border-lacquer bg-[#F8DAD7]/40' : 'border-line'}`}>
                  <input type="radio" name="method" className="mt-1 accent-lacquer" checked={method === value} onChange={() => setMethod(value)} />
                  <span>
                    <span className="block font-bold">{label}</span>
                    <span className="block text-sm text-muted">
                      {value === 'CASH_ON_DELIVERY' ? 'Pay the rider when your order arrives.' : 'A practice payment. No real money is charged.'}
                    </span>
                  </span>
                </label>
              ))}
            </div>
          </section>
        </div>

        <aside className="h-fit space-y-4 rounded-2xl border border-line bg-white p-5 lg:sticky lg:top-24">
          <h2 className="text-xl">Your order</h2>
          <ul className="space-y-2 text-sm">
            {cart.lines.map((l) => (
              <li key={l.key} className="flex justify-between gap-3">
                <span>{l.quantity} × {l.name}{l.variantName ? ` (${l.variantName})` : ''}</span>
                <span>{money(l.unitPrice * l.quantity)}</span>
              </li>
            ))}
          </ul>
          <div className="flex justify-between border-t border-line pt-3 text-sm">
            <span>Estimated items total</span>
            <span className="font-bold">{money(cart.estimate)}</span>
          </div>
          <p className="text-xs text-muted">The server adds the delivery fee and sets the final total. You will see it on the order page.</p>
          <ErrorBox error={error} />
          <Button size="lg" className="w-full" busy={busy} disabled={!date || !time || blockedById} onClick={place}>Place order</Button>
        </aside>
      </div>
    </>
  )
}
