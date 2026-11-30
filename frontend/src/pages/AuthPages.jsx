import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { api } from '../lib/api'
import { useAuth } from '../context/AuthContext'
import { useAction } from '../lib/hooks'
import Banderitas from '../components/Banderitas'
import { APP_NAME } from '../components/Layouts'
import { Button, ErrorBox, Field, inputCls } from '../components/ui'

function Shell({ title, children, footer }) {
  return (
    <div className="min-h-screen lg:grid lg:grid-cols-[1.1fr_1fr]">
      <section className="bg-leaf text-white">
        <Banderitas height={38} />
        <div className="px-8 py-10 lg:flex lg:min-h-[calc(100vh-38px)] lg:flex-col lg:justify-center lg:px-16">
          <p className="font-display text-5xl text-gold lg:text-7xl">{APP_NAME}</p>
          <p className="mt-4 max-w-md text-lg text-white/90">
            Order lechon and party food for your next celebration. Delivery needs at least 2 days notice.
          </p>
        </div>
      </section>
      <section className="flex items-center justify-center px-6 py-10">
        <div className="w-full max-w-md">
          <h1 className="mb-6 text-4xl text-leaf">{title}</h1>
          {children}
          <p className="mt-6 text-sm text-muted">{footer}</p>
        </div>
      </section>
    </div>
  )
}

export function Login() {
  const { user, login, notice, isAdmin } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const { busy, error, run } = useAction()
  const [form, setForm] = useState({ email: '', password: '' })

  if (user) return <Navigate to={isAdmin ? '/admin' : '/'} replace />

  const submit = (e) => {
    e.preventDefault()
    run(async () => {
      const me = await login(form.email.trim(), form.password)
      const admin = me.roles?.some((r) => String(r).replace(/^ROLE_/, '') === 'ADMIN')
      navigate(admin ? '/admin' : location.state?.from || '/', { replace: true })
    })
  }

  return (
    <Shell title="Log in" footer={<>New here? <Link className="font-bold text-lacquer underline" to="/register">Create an account</Link></>}>
      <form onSubmit={submit} className="space-y-4" noValidate>
        {notice && <p role="status" className="rounded-xl bg-gold-soft px-4 py-3 text-sm font-bold">{notice}</p>}
        <ErrorBox error={error} />
        <Field label="Email" error={error?.fieldErrors?.email}>
          <input className={inputCls} type="email" autoComplete="email" required value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })} />
        </Field>
        <Field label="Password" error={error?.fieldErrors?.password}>
          <input className={inputCls} type="password" autoComplete="current-password" required value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })} />
        </Field>
        <Button type="submit" size="lg" busy={busy} className="w-full" disabled={!form.email || !form.password}>Log in</Button>
      </form>
    </Shell>
  )
}

export function Register() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const { busy, error, run } = useAction()
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', password: '' })
  const [clientError, setClientError] = useState('')

  if (user) return <Navigate to="/" replace />

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const submit = (e) => {
    e.preventDefault()
    if (form.password.length < 5 || form.password.length > 30) {
      setClientError('Password must be 5 to 30 characters.')
      return
    }
    setClientError('')
    run(async () => {
      const body = { ...form, firstName: form.firstName.trim(), lastName: form.lastName.trim(), email: form.email.trim() }
      await api.post('/api/auth/register', body, { auth: false })
      await login(body.email, body.password)
      // Customers need an approved ID before ordering, so send them there first.
      navigate('/verification', { replace: true })
    })
  }

  const fe = error?.fieldErrors || {}
  return (
    <Shell title="Create your account" footer={<>Already registered? <Link className="font-bold text-lacquer underline" to="/login">Log in</Link></>}>
      <form onSubmit={submit} className="space-y-4" noValidate>
        <ErrorBox error={error} />
        <div className="grid grid-cols-2 gap-3">
          <Field label="First name" error={fe.firstName}>
            <input className={inputCls} required maxLength={30} autoComplete="given-name" value={form.firstName} onChange={set('firstName')} />
          </Field>
          <Field label="Last name" error={fe.lastName}>
            <input className={inputCls} required maxLength={30} autoComplete="family-name" value={form.lastName} onChange={set('lastName')} />
          </Field>
        </div>
        <Field label="Email" error={fe.email}>
          <input className={inputCls} type="email" required maxLength={100} autoComplete="email" value={form.email} onChange={set('email')} />
        </Field>
        <Field label="Password" hint="5 to 30 characters" error={clientError || fe.password}>
          <input className={inputCls} type="password" required autoComplete="new-password" value={form.password} onChange={set('password')} />
        </Field>
        <Button type="submit" size="lg" busy={busy} className="w-full"
          disabled={!form.firstName || !form.lastName || !form.email || !form.password}>
          Create account
        </Button>
      </form>
    </Shell>
  )
}
