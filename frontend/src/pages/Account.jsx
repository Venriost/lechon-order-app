import { useState } from 'react'
import { api } from '../lib/api'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'
import { useAction } from '../lib/hooks'
import { Button, Card, ErrorBox, Field, PageHeader, inputCls } from '../components/ui'

export default function Account() {
  const { user, setUser, clearSession } = useAuth()
  const toast = useToast()
  const profile = useAction()
  const pw = useAction()
  const [names, setNames] = useState({ firstName: user?.firstName || '', lastName: user?.lastName || '' })
  const [pass, setPass] = useState({ oldPassword: '', newPassword: '', newPassword2: '' })
  const [mismatch, setMismatch] = useState(false)

  const saveProfile = (e) => {
    e.preventDefault()
    profile.run(async () => {
      const updated = await api.put('/api/users/me', { firstName: names.firstName.trim(), lastName: names.lastName.trim() })
      setUser(updated)
      toast('Name saved')
    })
  }

  const changePassword = (e) => {
    e.preventDefault()
    if (pass.newPassword !== pass.newPassword2) { setMismatch(true); return }
    setMismatch(false)
    pw.run(async () => {
      await api.put('/api/users/me/password', pass)
      // The server ends every session after a password change.
      clearSession('Password changed. Log in with your new password.')
    })
  }

  const pf = profile.error?.fieldErrors || {}
  const pwf = pw.error?.fieldErrors || {}
  return (
    <div className="max-w-xl space-y-6">
      <PageHeader title="Account" />
      <Card>
        <h2 className="mb-1 text-xl">Your details</h2>
        <p className="mb-4 text-sm text-muted">{user?.email}. Your email cannot be changed here.</p>
        <form onSubmit={saveProfile} className="space-y-4">
          <ErrorBox error={profile.error} />
          <div className="grid grid-cols-2 gap-3">
            <Field label="First name" error={pf.firstName}>
              <input className={inputCls} required maxLength={30} value={names.firstName} onChange={(e) => setNames({ ...names, firstName: e.target.value })} />
            </Field>
            <Field label="Last name" error={pf.lastName}>
              <input className={inputCls} required maxLength={30} value={names.lastName} onChange={(e) => setNames({ ...names, lastName: e.target.value })} />
            </Field>
          </div>
          <Button type="submit" busy={profile.busy} disabled={!names.firstName || !names.lastName}>Save name</Button>
        </form>
      </Card>

      <Card>
        <h2 className="mb-1 text-xl">Change password</h2>
        <p className="mb-4 text-sm text-muted">You will be logged out and need to log in again.</p>
        <form onSubmit={changePassword} className="space-y-4">
          <ErrorBox error={pw.error} />
          <Field label="Current password" error={pwf.oldPassword}>
            <input className={inputCls} type="password" autoComplete="current-password" value={pass.oldPassword} onChange={(e) => setPass({ ...pass, oldPassword: e.target.value })} />
          </Field>
          <Field label="New password" hint="5 to 30 characters" error={pwf.newPassword}>
            <input className={inputCls} type="password" autoComplete="new-password" value={pass.newPassword} onChange={(e) => setPass({ ...pass, newPassword: e.target.value })} />
          </Field>
          <Field label="Confirm new password" error={mismatch ? 'The two new passwords do not match.' : pwf.newPassword2}>
            <input className={inputCls} type="password" autoComplete="new-password" value={pass.newPassword2} onChange={(e) => setPass({ ...pass, newPassword2: e.target.value })} />
          </Field>
          <Button type="submit" busy={pw.busy} disabled={!pass.oldPassword || !pass.newPassword || !pass.newPassword2}>Change password</Button>
        </form>
      </Card>
    </div>
  )
}
