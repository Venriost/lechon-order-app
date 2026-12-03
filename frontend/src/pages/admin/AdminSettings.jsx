import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../lib/api'
import { useAction, useFetch } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import { Button, ErrorBox, Field, Loading, PageHeader, inputCls } from '../../components/ui'

export default function AdminSettings() {
  const toast = useToast()
  const { data, loading, error, reload } = useFetch(() => api.get('/api/settings'), [])
  const [months, setMonths] = useState('')
  const save = useAction()

  useEffect(() => { if (data) setMonths(String(data.maxAdvanceMonths)) }, [data])

  const submit = (e) => {
    e.preventDefault()
    save.run(async () => {
      await api.put('/api/admin/settings', { maxAdvanceMonths: Number(months) })
      toast('Ordering limits saved')
      reload()
    })
  }

  const fe = save.error?.fieldErrors || {}
  const changed = data && String(data.maxAdvanceMonths) !== months
  return (
    <>
      <PageHeader title="Ordering limits" />
      {loading && !data && <Loading label="Loading limits" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && (
        <form onSubmit={submit} className="max-w-xl space-y-4 rounded-2xl border border-line bg-white p-5">
          <ErrorBox error={save.error} />
          <Field label="How far ahead customers can book (months)" hint="Calendar months from today, 1 to 24. Applies to new orders only." error={fe.maxAdvanceMonths}>
            <input className={inputCls} type="number" min={1} max={24} step={1} required value={months} onChange={(e) => setMonths(e.target.value)} />
          </Field>
          <div className="flex justify-end">
            <Button type="submit" busy={save.busy} disabled={!changed || months === ''}>Save limits</Button>
          </div>
        </form>
      )}
      <p className="mt-4 max-w-xl text-sm text-muted">
        The daily limit is set per category, for example Lechon. Open <Link to="/admin/categories" className="font-bold underline">Categories</Link> and
        edit "Max units per customer per delivery date".
      </p>
    </>
  )
}
