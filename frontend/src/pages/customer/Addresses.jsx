import { useState } from 'react'
import { api } from '../../lib/api'
import { useAction, useFetch, usePageClamp } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import AddressForm, { addressPayload, addressToForm, emptyAddress, validateAddress } from '../../components/AddressForm'
import { Button, ConfirmDialog, Empty, ErrorBox, Loading, Modal, PageHeader, Pagination } from '../../components/ui'

export default function Addresses() {
  const [page, setPage] = useState(0)
  const toast = useToast()
  const { data, loading, error, reload } = useFetch(
    () => api.get('/api/addresses', { page, size: 10, sort: 'createdAt', direction: 'desc' }),
    [page],
  )
  usePageClamp(data, page, setPage)
  const [editing, setEditing] = useState(null)   // null | 'new' | address
  const [form, setForm] = useState(emptyAddress)
  const [formError, setFormError] = useState('')
  const [removing, setRemoving] = useState(null)
  const save = useAction()
  const del = useAction()

  const openNew = () => { setForm(emptyAddress); setFormError(''); save.clearError(); setEditing('new') }
  const openEdit = (a) => { setForm(addressToForm(a)); setFormError(''); save.clearError(); setEditing(a) }

  const submit = (e) => {
    e.preventDefault()
    const msg = validateAddress(form)
    setFormError(msg)
    if (msg) return
    save.run(async () => {
      if (editing === 'new') await api.post('/api/addresses', addressPayload(form))
      else await api.put(`/api/addresses/${editing.id}`, addressPayload(form))
      toast('Address saved')
      setEditing(null)
      reload()
    })
  }

  const confirmDelete = () => del.run(async () => {
    await api.del(`/api/addresses/${removing.id}`)
    toast('Address deleted')
    setRemoving(null)
    reload()
  })

  return (
    <>
      <PageHeader title="Addresses"><Button onClick={openNew}>Add address</Button></PageHeader>
      {loading && !data && <Loading label="Loading your addresses" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && data.content.length === 0 && (
        <Empty title="No saved addresses" action={<Button onClick={openNew}>Add your first address</Button>}>
          Save where you want orders delivered so checkout is quicker.
        </Empty>
      )}
      {data && data.content.length > 0 && (
        <ul className="grid gap-4 md:grid-cols-2">
          {data.content.map((a) => (
            <li key={a.id} className="flex flex-col justify-between gap-3 rounded-2xl border border-line bg-white p-5">
              <div className="text-sm">
                <p className="text-base font-bold">{a.label || 'Saved address'}</p>
                <p>{a.fullAddress}</p>
                <p className="text-muted">GPS {a.latitude}, {a.longitude}</p>
                {a.deliveryInstructions && <p className="text-muted">Note: {a.deliveryInstructions}</p>}
              </div>
              <div className="flex gap-2">
                <Button variant="outline" size="sm" onClick={() => openEdit(a)}>Edit</Button>
                <Button variant="danger" size="sm" onClick={() => { del.clearError(); setRemoving(a) }}>Delete</Button>
              </div>
            </li>
          ))}
        </ul>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}

      <Modal open={!!editing} onClose={() => setEditing(null)} title={editing === 'new' ? 'Add address' : 'Edit address'}>
        <form onSubmit={submit} className="space-y-4">
          <ErrorBox error={save.error} />
          <AddressForm value={form} onChange={setForm} errors={save.error?.fieldErrors} />
          {formError && <p role="alert" className="text-sm font-bold text-lacquer">{formError}</p>}
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setEditing(null)}>Cancel</Button>
            <Button type="submit" busy={save.busy}>Save address</Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={!!removing}
        title="Delete this address?"
        confirmLabel="Delete address"
        danger
        busy={del.busy}
        error={del.error}
        onConfirm={confirmDelete}
        onClose={() => setRemoving(null)}
      >
        Past orders keep the address they were delivered to. You cannot delete an address while an order using it is in progress.
      </ConfirmDialog>
    </>
  )
}
