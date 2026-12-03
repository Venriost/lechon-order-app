import { useState } from 'react'
import { api } from '../../lib/api'
import { useAction, useFetch } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import { Badge, Button, ConfirmDialog, Empty, ErrorBox, Field, Loading, Modal, PageHeader, Pagination, Table, inputCls } from '../../components/ui'

const blank = { name: '', description: '', maxUnitsPerOrder: '', maxUnitsPerCustomerPerDay: '', active: true }

export default function AdminCategories() {
  const [page, setPage] = useState(0)
  const toast = useToast()
  const { data, loading, error, reload } = useFetch(() => api.get('/api/admin/categories', { page, size: 20 }), [page])
  const [editing, setEditing] = useState(null)   // null | 'new' | category
  const [form, setForm] = useState(blank)
  const [deactivating, setDeactivating] = useState(null)
  const save = useAction()
  const off = useAction()

  const payload = (f) => ({
    name: f.name.trim(),
    description: f.description.trim() || null,
    maxUnitsPerOrder: f.maxUnitsPerOrder === '' ? null : Number(f.maxUnitsPerOrder),
    maxUnitsPerCustomerPerDay: f.maxUnitsPerCustomerPerDay === '' ? null : Number(f.maxUnitsPerCustomerPerDay),
    active: f.active,
  })

  const openNew = () => { setForm(blank); save.clearError(); setEditing('new') }
  const openEdit = (c) => {
    setForm({ name: c.name, description: c.description || '', maxUnitsPerOrder: c.maxUnitsPerOrder ?? '', maxUnitsPerCustomerPerDay: c.maxUnitsPerCustomerPerDay ?? '', active: c.active })
    save.clearError()
    setEditing(c)
  }

  const submit = (e) => {
    e.preventDefault()
    save.run(async () => {
      if (editing === 'new') await api.post('/api/admin/categories', payload(form))
      else await api.put(`/api/admin/categories/${editing.id}`, payload(form))
      toast('Category saved')
      setEditing(null)
      reload()
    })
  }

  const deactivate = () => off.run(async () => {
    await api.del(`/api/admin/categories/${deactivating.id}`)
    toast('Category deactivated')
    setDeactivating(null)
    reload()
  })

  const reactivate = (c) => api.put(`/api/admin/categories/${c.id}`, {
    name: c.name, description: c.description, maxUnitsPerOrder: c.maxUnitsPerOrder,
    maxUnitsPerCustomerPerDay: c.maxUnitsPerCustomerPerDay, active: true,
  }).then(() => { toast('Category reactivated'); reload() }).catch((e) => toast(e.message, 'error'))

  const fe = save.error?.fieldErrors || {}
  return (
    <>
      <PageHeader title="Categories"><Button onClick={openNew}>Add category</Button></PageHeader>
      {loading && !data && <Loading label="Loading categories" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && data.content.length === 0 && <Empty title="No categories yet" action={<Button onClick={openNew}>Add a category</Button>}>Products must belong to a category.</Empty>}
      {data && data.content.length > 0 && (
        <Table head={['Name', 'Max units per order', 'Max per customer per day', 'Status', '']}>
          {data.content.map((c) => (
            <tr key={c.id}>
              <td className="px-4 py-3"><span className="block font-semibold">{c.name}</span><span className="text-muted">{c.description}</span></td>
              <td className="px-4 py-3">{c.maxUnitsPerOrder ?? 'No limit'}</td>
              <td className="px-4 py-3">{c.maxUnitsPerCustomerPerDay ?? 'No limit'}</td>
              <td className="px-4 py-3"><Badge tone={c.active ? 'green' : 'grey'}>{c.active ? 'Active' : 'Inactive'}</Badge></td>
              <td className="px-4 py-3 text-right">
                <div className="flex justify-end gap-2">
                  <Button size="sm" variant="outline" onClick={() => openEdit(c)}>Edit</Button>
                  {c.active
                    ? <Button size="sm" variant="danger" onClick={() => { off.clearError(); setDeactivating(c) }}>Deactivate</Button>
                    : <Button size="sm" variant="gold" onClick={() => reactivate(c)}>Reactivate</Button>}
                </div>
              </td>
            </tr>
          ))}
        </Table>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}

      <Modal open={!!editing} onClose={() => setEditing(null)} title={editing === 'new' ? 'Add category' : 'Edit category'}>
        <form onSubmit={submit} className="space-y-4">
          <ErrorBox error={save.error} />
          <Field label="Name" error={fe.name}>
            <input className={inputCls} required maxLength={100} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </Field>
          <Field label="Description (optional)" error={fe.description}>
            <textarea className={inputCls} rows={2} maxLength={500} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </Field>
          <Field label="Max units per order (optional)" hint="For example 5 for lechon. Leave empty for no limit." error={fe.maxUnitsPerOrder}>
            <input className={inputCls} type="number" min={1} step={1} value={form.maxUnitsPerOrder} onChange={(e) => setForm({ ...form, maxUnitsPerOrder: e.target.value })} />
          </Field>
          <Field label="Max units per customer per delivery date (optional)" hint="Counts all of one customer's orders for the same date. Cancelled orders do not count. Leave empty for no limit." error={fe.maxUnitsPerCustomerPerDay}>
            <input className={inputCls} type="number" min={1} step={1} value={form.maxUnitsPerCustomerPerDay} onChange={(e) => setForm({ ...form, maxUnitsPerCustomerPerDay: e.target.value })} />
          </Field>
          <label className="flex items-center gap-2 text-sm font-bold">
            <input type="checkbox" className="size-4 accent-lacquer" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
            Active (visible to customers)
          </label>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setEditing(null)}>Cancel</Button>
            <Button type="submit" busy={save.busy} disabled={!form.name.trim()}>Save category</Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog open={!!deactivating} title={`Deactivate ${deactivating?.name || ''}?`} confirmLabel="Deactivate" danger busy={off.busy} error={off.error} onConfirm={deactivate} onClose={() => setDeactivating(null)}>
        Customers will no longer see this category. Past orders keep their history. You can reactivate it later.
      </ConfirmDialog>
    </>
  )
}
