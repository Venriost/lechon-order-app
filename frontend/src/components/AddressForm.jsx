import { useState } from 'react'
import { Field, Button, inputCls } from './ui'

export const emptyAddress = { label: '', fullAddress: '', latitude: '', longitude: '', deliveryInstructions: '' }

export function addressToForm(a) {
  return {
    label: a.label || '',
    fullAddress: a.fullAddress || '',
    latitude: String(a.latitude ?? ''),
    longitude: String(a.longitude ?? ''),
    deliveryInstructions: a.deliveryInstructions || '',
  }
}

// Returns an error message, or '' when the form is valid. The server validates again.
export function validateAddress(v) {
  if (!v.fullAddress.trim()) return 'Enter the full address.'
  const lat = Number(v.latitude), lng = Number(v.longitude)
  if (v.latitude === '' || Number.isNaN(lat) || lat < -90 || lat > 90) return 'Latitude must be a number from -90 to 90.'
  if (v.longitude === '' || Number.isNaN(lng) || lng < -180 || lng > 180) return 'Longitude must be a number from -180 to 180.'
  return ''
}

export function addressPayload(v) {
  return {
    label: v.label.trim() || null,
    fullAddress: v.fullAddress.trim(),
    latitude: Number(v.latitude),
    longitude: Number(v.longitude),
    deliveryInstructions: v.deliveryInstructions.trim() || null,
  }
}

export default function AddressForm({ value, onChange, errors = {} }) {
  const [locating, setLocating] = useState(false)
  const [locError, setLocError] = useState('')
  const set = (k) => (e) => onChange({ ...value, [k]: e.target.value })

  const useMyLocation = () => {
    if (!navigator.geolocation) { setLocError('This browser cannot share your location. Enter the coordinates instead.'); return }
    setLocating(true)
    setLocError('')
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        onChange({ ...value, latitude: pos.coords.latitude.toFixed(6), longitude: pos.coords.longitude.toFixed(6) })
        setLocating(false)
      },
      () => { setLocError('Location is blocked or unavailable. Enter the coordinates instead.'); setLocating(false) },
      { enableHighAccuracy: true, timeout: 10000 },
    )
  }

  return (
    <div className="space-y-4">
      <Field label="Label (optional)" error={errors.label}>
        <input className={inputCls} maxLength={50} placeholder="Home, Office…" value={value.label} onChange={set('label')} />
      </Field>
      <Field label="Full address" error={errors.fullAddress}>
        <textarea className={inputCls} rows={2} maxLength={500} value={value.fullAddress} onChange={set('fullAddress')} />
      </Field>
      <div className="grid grid-cols-2 gap-3">
        <Field label="Latitude" error={errors.latitude}>
          <input className={inputCls} inputMode="decimal" placeholder="14.599512" value={value.latitude} onChange={set('latitude')} />
        </Field>
        <Field label="Longitude" error={errors.longitude}>
          <input className={inputCls} inputMode="decimal" placeholder="120.984222" value={value.longitude} onChange={set('longitude')} />
        </Field>
      </div>
      <div>
        <Button type="button" variant="outline" size="sm" busy={locating} onClick={useMyLocation}>Use my current location</Button>
        {locError && <p className="mt-1 text-xs font-bold text-lacquer">{locError}</p>}
      </div>
      <Field label="Delivery instructions (optional)" error={errors.deliveryInstructions}>
        <textarea className={inputCls} rows={2} maxLength={500} placeholder="Gate colour, landmarks, who to call" value={value.deliveryInstructions} onChange={set('deliveryInstructions')} />
      </Field>
    </div>
  )
}
