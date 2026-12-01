import { useState } from 'react'
import { api } from '../../lib/api'
import { useAction, useFetch, usePageClamp } from '../../lib/hooks'
import { useToast } from '../../context/ToastContext'
import { VERIFICATION_LABEL, dateTime } from '../../lib/format'
import { Badge, Button, Empty, ErrorBox, Field, Loading, Modal, PageHeader, Pagination, Table, inputCls, verificationTone } from '../../components/ui'

export default function AdminVerifications() {
  const [status, setStatus] = useState('PENDING')
  const [page, setPage] = useState(0)
  const [openId, setOpenId] = useState(null)
  const { data, loading, error, reload } = useFetch(
    () => api.get('/api/admin/identity-verifications', { status, page, size: 15, sort: 'submittedAt', direction: 'desc' }),
    [status, page],
  )

  usePageClamp(data, page, setPage)

  return (
    <>
      <PageHeader title="ID verifications">
        <select aria-label="Filter by status" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }} className="rounded-xl border-2 border-line bg-white px-3 py-2 text-sm">
          <option value="">All</option>
          {Object.entries(VERIFICATION_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
      </PageHeader>

      {loading && !data && <Loading label="Loading submissions" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && data.content.length === 0 && <Empty title="Nothing to review">{status === 'PENDING' ? 'No IDs are waiting for review.' : 'No submissions match this filter.'}</Empty>}
      {data && data.content.length > 0 && (
        <div className={loading ? 'opacity-60' : ''}>
          <Table head={['ID type', 'ID number', 'Submitted', 'Status', '']}>
            {data.content.map((v) => (
              <tr key={v.id}>
                <td className="px-4 py-3 font-semibold">{v.idType}</td>
                <td className="px-4 py-3">{v.idNumber}</td>
                <td className="px-4 py-3">{dateTime(v.submittedAt)}</td>
                <td className="px-4 py-3"><Badge tone={verificationTone(v.status)}>{VERIFICATION_LABEL[v.status]}</Badge></td>
                <td className="px-4 py-3 text-right"><Button size="sm" variant="outline" onClick={() => setOpenId(v.id)}>Review</Button></td>
              </tr>
            ))}
          </Table>
        </div>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}

      <Modal open={!!openId} onClose={() => setOpenId(null)} title="Review ID">
        {openId && <Review id={openId} onDone={() => { setOpenId(null); reload() }} />}
      </Modal>
    </>
  )
}

function Review({ id, onDone }) {
  const toast = useToast()
  const { data, loading, error, reload } = useFetch(() => api.get(`/api/admin/identity-verifications/${id}`), [id])
  const act = useAction()
  const [reason, setReason] = useState('')
  const [rejecting, setRejecting] = useState(false)

  if (loading && !data) return <Loading label="Loading ID" />
  if (error) return <ErrorBox error={error} onRetry={reload} />
  if (!data) return null

  const approve = () => act.run(async () => { await api.patch(`/api/admin/identity-verifications/${id}/approve`); toast('ID approved'); onDone() })
  const reject = () => act.run(async () => {
    await api.patch(`/api/admin/identity-verifications/${id}/reject`, reason.trim() ? { reason: reason.trim() } : {})
    toast('ID rejected')
    onDone()
  })

  return (
    <div className="space-y-4">
      <dl className="grid grid-cols-[8rem_1fr] gap-y-2 text-sm">
        <dt className="text-muted">ID type</dt><dd className="font-semibold">{data.idType}</dd>
        <dt className="text-muted">ID number</dt><dd className="font-semibold">{data.idNumber}</dd>
        <dt className="text-muted">Submitted</dt><dd>{dateTime(data.submittedAt)}</dd>
        <dt className="text-muted">Status</dt><dd><Badge tone={verificationTone(data.status)}>{VERIFICATION_LABEL[data.status]}</Badge></dd>
        {data.reviewedAt && (<><dt className="text-muted">Reviewed</dt><dd>{dateTime(data.reviewedAt)}</dd></>)}
        {data.rejectionReason && (<><dt className="text-muted">Reason</dt><dd>{data.rejectionReason}</dd></>)}
      </dl>
      <p className="text-xs text-muted">This is a simulated check. Nothing is verified against a government source.</p>
      <ErrorBox error={act.error} />
      {data.status === 'PENDING' && !rejecting && (
        <div className="flex justify-end gap-2">
          <Button variant="danger" onClick={() => setRejecting(true)}>Reject</Button>
          <Button busy={act.busy} onClick={approve}>Approve</Button>
        </div>
      )}
      {data.status === 'PENDING' && rejecting && (
        <div className="space-y-3">
          <Field label="Reason (optional)" hint="The customer will see this.">
            <textarea className={inputCls} rows={3} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
          </Field>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setRejecting(false)}>Back</Button>
            <Button variant="danger" busy={act.busy} onClick={reject}>Reject ID</Button>
          </div>
        </div>
      )}
    </div>
  )
}
