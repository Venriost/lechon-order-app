import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../lib/api'
import { useAction, useFetch } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import { fetchMyVerification } from '../../lib/verification'
import { VERIFICATION_LABEL, dateTime } from '../../lib/format'
import { Badge, Button, Card, ErrorBox, Field, Loading, PageHeader, inputCls, verificationTone } from '../../components/ui'

const ID_TYPES = ["Driver's license", 'Passport', 'UMID', 'National ID (PhilSys)', 'Postal ID', 'Student ID']

export default function Verification() {
  const toast = useToast()
  const { data, loading, error, reload } = useFetch(fetchMyVerification, [])
  const submit = useAction()
  const [form, setForm] = useState({ idType: ID_TYPES[0], idNumber: '' })

  if (loading && !data) return <Loading label="Loading your verification" />
  if (error) return <ErrorBox error={error} onRetry={reload} />

  const current = data?.current
  const canSubmit = !current || current.status === 'REJECTED'
  const fe = submit.error?.fieldErrors || {}

  const send = (e) => {
    e.preventDefault()
    submit.run(async () => {
      await api.post('/api/identity-verifications', { idType: form.idType.trim(), idNumber: form.idNumber.trim() })
      toast('ID submitted for review')
      setForm({ ...form, idNumber: '' })
      reload()
    })
  }

  return (
    <div className="max-w-2xl space-y-6">
      <PageHeader title="ID verification" />
      <p className="text-muted">
        An admin must approve your ID before you can place orders. This is a simulated check: use fictional ID values only.
        Nothing is checked against a government source.
      </p>

      {current && (
        <Card>
          <div className="mb-2 flex items-center justify-between gap-3">
            <h2 className="text-xl">Current status</h2>
            <Badge tone={verificationTone(current.status)}>{VERIFICATION_LABEL[current.status]}</Badge>
          </div>
          <p className="text-sm">{current.idType} · {current.idNumber}</p>
          <p className="text-sm text-muted">Submitted {dateTime(current.submittedAt)}</p>
          {current.status === 'REJECTED' && current.rejectionReason && (
            <p className="mt-2 rounded-xl bg-[#F8DAD7] px-3 py-2 text-sm font-bold text-[#8A1812]">Reason: {current.rejectionReason}</p>
          )}
          {current.status === 'PENDING' && <p className="mt-2 text-sm">We will update this page once an admin reviews it.</p>}
          {current.status === 'APPROVED' && (
            <p className="mt-2 text-sm">You can place orders. <Link to="/" className="font-bold text-lacquer underline">Go to the menu</Link></p>
          )}
        </Card>
      )}

      {canSubmit && (
        <Card>
          <h2 className="mb-3 text-xl">{current ? 'Submit your ID again' : 'Submit your ID'}</h2>
          <form onSubmit={send} className="space-y-4">
            <ErrorBox error={submit.error} />
            <Field label="ID type" error={fe.idType}>
              <input className={inputCls} list="id-types" maxLength={50} required value={form.idType} onChange={(e) => setForm({ ...form, idType: e.target.value })} />
              <datalist id="id-types">{ID_TYPES.map((t) => <option key={t} value={t} />)}</datalist>
            </Field>
            <Field label="ID number" error={fe.idNumber}>
              <input className={inputCls} maxLength={50} required value={form.idNumber} onChange={(e) => setForm({ ...form, idNumber: e.target.value })} />
            </Field>
            <Button type="submit" busy={submit.busy} disabled={!form.idType.trim() || !form.idNumber.trim()}>Submit for review</Button>
          </form>
        </Card>
      )}

      {data?.history?.length > 1 && (
        <Card>
          <h2 className="mb-3 text-xl">History</h2>
          <ul className="space-y-2 text-sm">
            {data.history.map((h) => (
              <li key={h.id} className="flex items-center justify-between gap-3">
                <span>{h.idType} · {dateTime(h.submittedAt)}</span>
                <Badge tone={verificationTone(h.status)}>{VERIFICATION_LABEL[h.status]}</Badge>
              </li>
            ))}
          </ul>
        </Card>
      )}
    </div>
  )
}
