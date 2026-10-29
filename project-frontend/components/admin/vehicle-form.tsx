'use client'
import { useState } from 'react'
import { useRouter } from 'next/navigation'
import Link from 'next/link'
import { adminRequest } from '@/lib/admin/client'
import type { Vehicle } from '@/lib/admin/types'
import { Field, Notice, Options, SaveButton } from './admin-ui'
export function VehicleForm({ vehicle }: { vehicle?: Vehicle }) {
  const router = useRouter()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [success, setSuccess] = useState(false)
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setSuccess(false)
    const form = new FormData(event.currentTarget)
    const body = Object.fromEntries(form)
    try {
      const saved = await adminRequest<Vehicle>(
        vehicle ? `vehicles/${vehicle.id}` : 'vehicles',
        vehicle ? 'PATCH' : 'POST',
        body,
      )
      if (vehicle) setSuccess(true)
      else router.push(`/admin/vehicles/${saved.id}?tab=sections`)
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <form onSubmit={submit} className="admin-panel">
      {error && <Notice error>{error}</Notice>}
      {success && <Notice>Đã lưu thông tin phương tiện.</Notice>}
      <div className="admin-form-grid">
        <Field label="Mã phương tiện *">
          <input
            name="code"
            required
            maxLength={40}
            placeholder="VD: SE1"
            defaultValue={vehicle?.code}
          />
        </Field>
        <Field label="Tên phương tiện *">
          <input
            name="name"
            required
            maxLength={100}
            placeholder="VD: Tàu Thống Nhất SE1"
            defaultValue={vehicle?.name}
          />
        </Field>
        <Field label="Loại phương tiện *">
          <select
            name="vehicleType"
            defaultValue={vehicle?.vehicleType ?? 'TRAIN'}
          >
            <Options values={['TRAIN', 'BUS']} />
          </select>
        </Field>
        <Field label="Đơn vị vận hành *">
          <input
            name="operator"
            required
            maxLength={100}
            placeholder="Tên đơn vị vận hành / nhà xe"
            defaultValue={vehicle?.operator}
          />
        </Field>
        <Field label="Trạng thái">
          <select name="status" defaultValue={vehicle?.status ?? 'ACTIVE'}>
            <Options values={['ACTIVE', 'MAINTENANCE', 'INACTIVE']} />
          </select>
        </Field>
      </div>
      <div className="admin-form-actions">
        <Link className="admin-btn" href="/admin/vehicles">
          Quay lại
        </Link>
        <SaveButton busy={busy}>
          {vehicle ? 'Lưu thay đổi' : 'Tạo & cấu hình ghế'}
        </SaveButton>
      </div>
    </form>
  )
}
