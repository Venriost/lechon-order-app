import { useState } from 'react'
import { api } from '../../lib/api'
import { useFetch } from '../../lib/hooks'
import { VERIFICATION_LABEL, dateTime } from '../../lib/format'
import { Badge, Empty, ErrorBox, Loading, PageHeader, Pagination, Table, verificationTone } from '../../components/ui'

const SORTS = {
  'createdAt:desc': { label: 'Newest first', sort: 'createdAt', direction: 'desc' },
  'lastName:asc': { label: 'Last name, A to Z', sort: 'lastName', direction: 'asc' },
  'email:asc': { label: 'Email, A to Z', sort: 'email', direction: 'asc' },
}

export default function AdminCustomers() {
  const [sortKey, setSortKey] = useState('createdAt:desc')
  const [page, setPage] = useState(0)
  const { sort, direction } = SORTS[sortKey]
  const { data, loading, error, reload } = useFetch(() => api.get('/api/admin/customers', { page, size: 15, sort, direction }), [sortKey, page])

  return (
    <>
      <PageHeader title="Customers">
        <select aria-label="Sort customers" value={sortKey} onChange={(e) => { setSortKey(e.target.value); setPage(0) }} className="rounded-xl border-2 border-line bg-white px-3 py-2 text-sm">
          {Object.entries(SORTS).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
        </select>
      </PageHeader>
      {loading && !data && <Loading label="Loading customers" />}
      <ErrorBox error={error} onRetry={reload} />
      {data && data.content.length === 0 && <Empty title="No customers yet">Customers appear here after they register.</Empty>}
      {data && data.content.length > 0 && (
        <div className={loading ? 'opacity-60' : ''}>
          <Table head={['Name', 'Email', 'Joined', 'ID status']}>
            {data.content.map((c) => (
              <tr key={c.id}>
                <td className="px-4 py-3 font-semibold">{c.firstName} {c.lastName}</td>
                <td className="px-4 py-3">{c.email}</td>
                <td className="px-4 py-3">{dateTime(c.createdAt)}</td>
                <td className="px-4 py-3">
                  {c.verificationStatus
                    ? <Badge tone={verificationTone(c.verificationStatus)}>{VERIFICATION_LABEL[c.verificationStatus]}</Badge>
                    : <span className="text-muted">Not submitted</span>}
                </td>
              </tr>
            ))}
          </Table>
        </div>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
    </>
  )
}
