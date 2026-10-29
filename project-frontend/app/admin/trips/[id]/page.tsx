'use client'
import { use, useState } from 'react'
import Link from 'next/link'
import type { Trip, Vehicle, Route } from '@/lib/admin/types'
import {
  adminRequest,
  displayDate,
  instant,
  localDate,
} from '@/lib/admin/client'
import { TripSeats } from '@/components/admin/trip-seats'
import { label } from '@/lib/admin/types'
import {
  Badge,
  Field,
  Notice,
  Options,
  PageHeader,
  ResourceState,
  SaveButton,
  useResource,
} from '@/components/admin/admin-ui'
export default function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params)
  const state = useResource<Trip>(`trips/${id}`)
  return (
    <>
      <PageHeader
        back="/admin/trips"
        eyebrow="QUẢN LÝ CHUYẾN"
        title={state.data?.tripCode ?? 'Chi tiết chuyến'}
        description="Theo dõi thông tin chuyến và cập nhật trạng thái theo luồng vận hành."
      />
      <ResourceState {...state}>
        {state.data && <TripDetail trip={state.data} onSaved={state.reload} />}
      </ResourceState>
    </>
  )
}
function TripDetail({ trip, onSaved }: { trip: Trip; onSaved: () => void }) {
  const vehicle = useResource<Vehicle>(`vehicles/${trip.vehicleId}`)
  const route = useResource<Route>(`routes/${trip.routeId}`)
  const [tab, setTab] = useState('info')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const transitions: Record<string, string[]> = {
    SCHEDULED: ['BOARDING'],
    BOARDING: ['DEPARTED'],
    DEPARTED: ['ARRIVED'],
  }
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    const data = new FormData(event.currentTarget)
    const open = String(data.get('bookingOpenAt') ?? ''),
      close = String(data.get('bookingCloseAt') ?? '')
    try {
      if (open && close && instant(close) <= instant(open))
        throw new Error('Giờ đóng bán phải sau giờ mở bán.')
      await adminRequest(`trips/${trip.id}`, 'PATCH', {
        tripCode: data.get('tripCode'),
        status: data.get('status'),
        ...(open !== localDate(trip.bookingOpenAt)
          ? { bookingOpenAt: open ? instant(open) : null }
          : {}),
        ...(close !== localDate(trip.bookingCloseAt)
          ? { bookingCloseAt: close ? instant(close) : null }
          : {}),
      })
      onSaved()
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <div className="admin-tabs" role="tablist" aria-label="Chi tiết chuyến">
        <button
          role="tab"
          aria-selected={tab === 'info'}
          onClick={() => setTab('info')}
        >
          Thông tin & vận hành
        </button>
        <button
          role="tab"
          aria-selected={tab === 'seats'}
          onClick={() => setTab('seats')}
        >
          Ghế trong chuyến
        </button>
      </div>
      {tab === 'seats' ? (
        <TripSeats tripId={trip.id} />
      ) : (
        <div className="admin-form-aside">
          <form className="admin-panel" onSubmit={submit}>
            {error && <Notice error>{error}</Notice>}
            <div className="admin-form-grid">
              <Field label="Mã chuyến *">
                <input
                  name="tripCode"
                  required
                  maxLength={40}
                  defaultValue={trip.tripCode}
                />
              </Field>
              <Field label="Trạng thái">
                <select name="status" defaultValue={trip.status}>
                  <Options
                    values={[trip.status, ...(transitions[trip.status] ?? [])]}
                  />
                </select>
              </Field>
              <Field label="Mở bán (UTC+7)">
                <input
                  name="bookingOpenAt"
                  type="datetime-local"
                  defaultValue={localDate(trip.bookingOpenAt)}
                />
              </Field>
              <Field label="Đóng bán (UTC+7)">
                <input
                  name="bookingCloseAt"
                  type="datetime-local"
                  defaultValue={localDate(trip.bookingCloseAt)}
                />
              </Field>
            </div>
            <div className="admin-form-actions">
              <SaveButton busy={busy} />
            </div>
          </form>
          <aside className="admin-panel admin-aside">
            <Badge value={trip.status} />
            <dl className="admin-spaced">
              <dt>Tuyến</dt>
              <dd>
                <Link href={`/admin/routes/${trip.routeId}`}>
                  {route.data?.name ?? 'Xem tuyến →'}
                </Link>
              </dd>
              <dt className="admin-spaced">Phương tiện</dt>
              <dd>
                <Link href={`/admin/vehicles/${trip.vehicleId}`}>
                  {vehicle.data?.name ?? 'Xem phương tiện →'}
                </Link>
              </dd>
              <dt className="admin-spaced">Khởi hành</dt>
              <dd>{displayDate(trip.departureAt)}</dd>
              <dt className="admin-spaced">Đến nơi</dt>
              <dd>{displayDate(trip.arrivalAt)}</dd>
            </dl>
            <p className="admin-spaced">
              Tuyến, phương tiện và giờ chạy đã được dùng để khởi tạo chuyến,
              hiện không thể thay đổi ở đây.
            </p>
            <p className="admin-spaced">
              {(transitions[trip.status] ?? []).length
                ? `Bước tiếp theo: ${label(transitions[trip.status][0])}.`
                : 'Chuyến đã kết thúc.'}{' '}
              Chức năng hủy chuyến chưa khả dụng.
            </p>
          </aside>
        </div>
      )}
    </>
  )
}
