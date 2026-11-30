import { useState } from 'react'
import { api } from '../../lib/api'
import { useAction, useFetch } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import { money } from '../../lib/format'
import { Badge, Button, ConfirmDialog, Empty, ErrorBox, Field, Loading, Modal, PageHeader, Pagination, Table, inputCls } from '../../components/ui'

const priceOrNull = (v) => (String(v).trim() === '' ? null : Number(v))

export default function AdminProducts() {
  const [page, setPage] = useState(0)
  const [categoryId, setCategoryId] = useState('')
  const toast = useToast()
  const categories = useFetch(() => api.get('/api/admin/categories', { size: 100 }), [])
  const { data, loading, error, reload } = useFetch(() => api.get('/api/admin/products', { categoryId, page, size: 15 }), [categoryId, page])
  const [editing, setEditing] = useState(null)   // null | 'new' | product
  const [deactivating, setDeactivating] = useState(null)
  const off = useAction()
  const cats = categories.data?.content || []

  const deactivate = () => off.run(async () => {
    await api.del(`/api/admin/products/${deactivating.id}`)
    toast('Product deactivated')
    setDeactivating(null)
    reload()
  })

  const reactivate = (p) => api.put(`/api/admin/products/${p.id}`, {
    categoryId: p.categoryId, name: p.name, description: p.description, price: p.price, imageReference: p.imageReference, active: true,
  }).then(() => { toast('Product reactivated'); reload() }).catch((e) => toast(e.message, 'error'))

  return (
    <>
      <PageHeader title="Products">
        <select aria-label="Filter by category" value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setPage(0) }} className="rounded-xl border-2 border-line bg-white px-3 py-2 text-sm">
          <option value="">All categories</option>
          {cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <Button onClick={() => setEditing('new')} disabled={cats.length === 0}>Add product</Button>
      </PageHeader>

      {categories.data && cats.length === 0 && <p className="mb-4 rounded-xl bg-gold-soft px-4 py-3 text-sm font-semibold">Create a category first. Every product needs one.</p>}
      {loading && !data && <Loading label="Loading products" />}
      <ErrorBox error={error || categories.error} onRetry={reload} />
      {data && data.content.length === 0 && <Empty title="No products found">{categoryId ? 'This category has no products.' : 'Add your first product to start taking orders.'}</Empty>}
      {data && data.content.length > 0 && (
        <div className={loading ? 'opacity-60' : ''}>
          <Table head={['Product', 'Category', 'Price', 'Status', '']}>
            {data.content.map((p) => (
              <tr key={p.id}>
                <td className="px-4 py-3 font-semibold">{p.name}</td>
                <td className="px-4 py-3">{p.categoryName}</td>
                <td className="px-4 py-3">{p.price != null ? money(p.price) : <span className="text-muted">Set by variants</span>}</td>
                <td className="px-4 py-3"><Badge tone={p.active ? 'green' : 'grey'}>{p.active ? 'Active' : 'Inactive'}</Badge></td>
                <td className="px-4 py-3 text-right">
                  <div className="flex justify-end gap-2">
                    <Button size="sm" variant="outline" onClick={() => setEditing(p)}>Edit</Button>
                    {p.active
                      ? <Button size="sm" variant="danger" onClick={() => { off.clearError(); setDeactivating(p) }}>Deactivate</Button>
                      : <Button size="sm" variant="gold" onClick={() => reactivate(p)}>Reactivate</Button>}
                  </div>
                </td>
              </tr>
            ))}
          </Table>
        </div>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}

      <Modal open={!!editing} onClose={() => { setEditing(null); reload() }} title={editing === 'new' ? 'Add product' : 'Edit product'} wide>
        {editing && <Editor key={editing === 'new' ? 'new' : editing.id} initial={editing === 'new' ? null : editing} categories={cats} onClose={() => { setEditing(null); reload() }} />}
      </Modal>

      <ConfirmDialog open={!!deactivating} title={`Deactivate ${deactivating?.name || ''}?`} confirmLabel="Deactivate" danger busy={off.busy} error={off.error} onConfirm={deactivate} onClose={() => setDeactivating(null)}>
        Customers will no longer see this product. Past orders keep their history. You can reactivate it later.
      </ConfirmDialog>
    </>
  )
}

function Editor({ initial, categories, onClose }) {
  const toast = useToast()
  const save = useAction()
  const [product, setProduct] = useState(initial)   // becomes set after the first save so variants can be added
  const [form, setForm] = useState({
    categoryId: initial?.categoryId || categories[0]?.id || '',
    name: initial?.name || '',
    description: initial?.description || '',
    price: initial?.price ?? '',
    imageReference: initial?.imageReference || '',
    active: initial?.active ?? true,
  })
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const submit = (e) => {
    e.preventDefault()
    const body = {
      categoryId: form.categoryId,
      name: form.name.trim(),
      description: form.description.trim() || null,
      price: priceOrNull(form.price),
      imageReference: form.imageReference.trim() || null,
      active: form.active,
    }
    save.run(async () => {
      const saved = product
        ? await api.put(`/api/admin/products/${product.id}`, body)
        : await api.post('/api/admin/products', body)
      setProduct(saved)
      toast(product ? 'Product saved' : 'Product created. You can add variants below.')
    })
  }

  const fe = save.error?.fieldErrors || {}
  return (
    <div className="space-y-8">
      <form onSubmit={submit} className="space-y-4">
        <ErrorBox error={save.error} />
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Name" error={fe.name}>
            <input className={inputCls} required maxLength={150} value={form.name} onChange={set('name')} />
          </Field>
          <Field label="Category" error={fe.categoryId}>
            <select className={inputCls} value={form.categoryId} onChange={set('categoryId')}>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </Field>
        </div>
        <Field label="Description (optional)" error={fe.description}>
          <textarea className={inputCls} rows={2} maxLength={1000} value={form.description} onChange={set('description')} />
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Price in PHP (optional)" hint="Leave empty if the price comes from variants." error={fe.price}>
            <input className={inputCls} type="number" min="0.01" step="0.01" value={form.price} onChange={set('price')} />
          </Field>
          <Field label="Image URL (optional)" hint="A link starting with https://" error={fe.imageReference}>
            <input className={inputCls} maxLength={500} value={form.imageReference} onChange={set('imageReference')} />
          </Field>
        </div>
        <label className="flex items-center gap-2 text-sm font-bold">
          <input type="checkbox" className="size-4 accent-lacquer" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
          Active (visible to customers)
        </label>
        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={onClose}>Close</Button>
          <Button type="submit" busy={save.busy} disabled={!form.name.trim() || !form.categoryId}>{product ? 'Save product' : 'Create product'}</Button>
        </div>
      </form>

      {product && <Variants productId={product.id} basePrice={product.price} />}
    </div>
  )
}

function Variants({ productId, basePrice }) {
  const toast = useToast()
  const { data, loading, error, reload } = useFetch(() => api.get(`/api/admin/products/${productId}`), [productId])
  const [editing, setEditing] = useState(null)   // null | 'new' | variant
  const [form, setForm] = useState({ name: '', price: '', active: true })
  const act = useAction()

  const openNew = () => { setForm({ name: '', price: '', active: true }); act.clearError(); setEditing('new') }
  const openEdit = (v) => { setForm({ name: v.name, price: v.price ?? '', active: v.active }); act.clearError(); setEditing(v) }

  const submit = (e) => {
    e.preventDefault()
    const body = { name: form.name.trim(), price: priceOrNull(form.price), active: form.active }
    act.run(async () => {
      if (editing === 'new') await api.post(`/api/admin/products/${productId}/variants`, body)
      else await api.put(`/api/admin/products/${productId}/variants/${editing.id}`, body)
      toast('Variant saved')
      setEditing(null)
      reload()
    })
  }

  const deactivate = (v) => api.del(`/api/admin/products/${productId}/variants/${v.id}`)
    .then(() => { toast('Variant deactivated'); reload() }).catch((e) => toast(e.message, 'error'))
  const reactivate = (v) => api.put(`/api/admin/products/${productId}/variants/${v.id}`, { name: v.name, price: v.price, active: true })
    .then(() => { toast('Variant reactivated'); reload() }).catch((e) => toast(e.message, 'error'))

  const fe = act.error?.fieldErrors || {}
  return (
    <section className="border-t border-line pt-6">
      <div className="mb-3 flex items-center justify-between gap-3">
        <h3 className="text-xl">Variants</h3>
        {!editing && <Button size="sm" onClick={openNew}>Add variant</Button>}
      </div>
      <p className="mb-3 text-sm text-muted">Sizes or options such as Small or Large. A variant without a price uses the product price.</p>

      {loading && !data && <Loading label="Loading variants" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && data.variants.length === 0 && !editing && <p className="text-sm text-muted">No variants. Customers will order the product at its own price.</p>}

      {data && data.variants.length > 0 && (
        <ul className="divide-y divide-line rounded-xl border border-line">
          {data.variants.map((v) => (
            <li key={v.id} className="flex flex-wrap items-center justify-between gap-3 px-4 py-3">
              <div>
                <span className="font-semibold">{v.name}</span>{' '}
                <span className="text-sm text-muted">{v.price != null ? money(v.price) : `Product price (${money(basePrice)})`}</span>{' '}
                <Badge tone={v.active ? 'green' : 'grey'}>{v.active ? 'Active' : 'Inactive'}</Badge>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => openEdit(v)}>Edit</Button>
                {v.active
                  ? <Button size="sm" variant="danger" onClick={() => deactivate(v)}>Deactivate</Button>
                  : <Button size="sm" variant="gold" onClick={() => reactivate(v)}>Reactivate</Button>}
              </div>
            </li>
          ))}
        </ul>
      )}

      {editing && (
        <form onSubmit={submit} className="mt-4 space-y-4 rounded-xl bg-leaf-soft p-4">
          <ErrorBox error={act.error} />
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Variant name" error={fe.name}>
              <input className={inputCls} required maxLength={100} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </Field>
            <Field label="Price in PHP (optional)" error={fe.price}>
              <input className={inputCls} type="number" min="0.01" step="0.01" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} />
            </Field>
          </div>
          <label className="flex items-center gap-2 text-sm font-bold">
            <input type="checkbox" className="size-4 accent-lacquer" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
            Active
          </label>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setEditing(null)}>Cancel</Button>
            <Button type="submit" busy={act.busy} disabled={!form.name.trim()}>Save variant</Button>
          </div>
        </form>
      )}
    </section>
  )
}
