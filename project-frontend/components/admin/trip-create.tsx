'use client'
import { useEffect, useState } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import {
  adminRequest,
  allPages,
  instant,
  vehicleLayout,
} from '@/lib/admin/client'
import type {
  Route,
  RouteDetail,
  Seat,
  Station,
  Trip,
  Vehicle,
} from '@/lib/admin/types'
import { label } from '@/lib/admin/types'
import { activeSeatClasses } from '@/lib/admin/trip-plan'
import {
  Field,
  Notice,
  PageHeader,
  ResourceState,
  SaveButton,
} from './admin-ui'
export function TripCreate({
  initialVehicle = '',
}: {
  initialVehicle?: string
}) {
  const router = useRouter()
  const [routes, setRoutes] = useState<Route[]>([])
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [vehicleRefresh, setVehicleRefresh] = useState(0)
  const [vehicleError, setVehicleError] = useState('')
  const [stations, setStations] = useState<Station[]>([])
  const [vehicleId, setVehicleId] = useState(initialVehicle)
  const [routeId, setRouteId] = useState('')
  const [origin, setOrigin] = useState('')
  const [destination, setDestination] = useState('')
  const [seats, setSeats] = useState<Seat[]>([])
  const [loading, setLoading] = useState(true)
  const [layoutLoading, setLayoutLoading] = useState(false)
  const [layoutError, setLayoutError] = useState('')
  const [loadError, setLoadError] = useState('')
  const [revision, setRevision] = useState(0)
  const [prices, setPrices] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const vehicle = vehicles.find((v) => v.id === vehicleId)
  const route = routes.find((r) => r.id === routeId)
  const classes = activeSeatClasses(seats)
  useEffect(() => {
    const refresh = () => setVehicleRefresh(n => n + 1)
    window.addEventListener('focus', refresh)
    return () => window.removeEventListener('focus', refresh)
  }, [])
  useEffect(() => {
    if (!vehicleRefresh) return
    const controller = new AbortController()
    setVehicleError('')
    allPages<Vehicle>('vehicles', undefined, controller.signal)
      .then(values => { if (!controller.signal.aborted) setVehicles(values) })
      .catch(e => { if (!controller.signal.aborted) setVehicleError(e.message) })
    return () => controller.abort()
  }, [vehicleRefresh])
  useEffect(() => {
    setVehicleId(initialVehicle)
  }, [initialVehicle])
  useEffect(() => {
    const controller = new AbortController()
    setLoading(true)
    setLoadError('')
    Promise.all([
      adminRequest<Route[]>(
        'routes?isActive=true',
        'GET',
        undefined,
        controller.signal,
      ),
      allPages<Vehicle>('vehicles', undefined, controller.signal),
      allPages<Station>('stations?status=true', undefined, controller.signal),
    ])
      .then(([r, v, s]) => {
        if (!controller.signal.aborted) {
          setRoutes(r)
          setVehicles(v)
          setStations(s)
        }
      })
      .catch((e) => {
        if (!controller.signal.aborted) setLoadError(e.message)
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [revision])
  useEffect(() => {
    const controller = new AbortController()
    setSeats([])
    setPrices({})
    setLayoutError('')
    if (!vehicleId) {
      setLayoutLoading(false)
      return
    }
    setLayoutLoading(true)
    vehicleLayout(vehicleId, controller.signal)
      .then((layout) => {
        if (!controller.signal.aborted) setSeats(layout.seats)
      })
      .catch((e) => {
        if (!controller.signal.aborted) setLayoutError(e.message)
      })
      .finally(() => {
        if (!controller.signal.aborted) setLayoutLoading(false)
      })
    return () => controller.abort()
  }, [vehicleId, revision])
  useEffect(() => {
    const controller = new AbortController()
    setOrigin('')
    setDestination('')
    if (!routeId) return
    adminRequest<RouteDetail>(
      `routes/${routeId}`,
      'GET',
      undefined,
      controller.signal,
    )
      .then((r) => {
        if (controller.signal.aborted) return
        const stops = [...r.stops].sort(
          (a, b) => a.stopSequence - b.stopSequence,
        )
        if (stops.length >= 2) {
          setOrigin(
            stations.find((s) => s.code === stops[0].station.code)?.id ?? '',
          )
          setDestination(
            stations.find(
              (s) => s.code === stops[stops.length - 1].station.code,
            )?.id ?? '',
          )
        }
      })
      .catch((e) => {
        if (!controller.signal.aborted) setError(e.message)
      })
    return () => controller.abort()
  }, [routeId, stations])
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    const data = new FormData(event.currentTarget)
    try {
      if (!vehicle || vehicle.status !== 'ACTIVE')
        throw new Error('Phương tiện phải đang hoạt động.')
      if (!route || !origin || !destination || origin === destination)
        throw new Error('Chọn hành trình, nơi đi và nơi đến khác nhau.')
      if (
        (route.transportType === 'RAILWAY' ? 'TRAIN' : 'BUS') !==
        vehicle.vehicleType
      )
        throw new Error('Loại phương tiện không phù hợp với hành trình.')
      if (layoutLoading || layoutError)
        throw new Error(layoutError || 'Đang tải sơ đồ ghế.')
      const active = seats.filter((s) => s.active)
      if (!active.length)
        throw new Error('Phương tiện chưa có ghế mẫu hoạt động.')
      if (new Set(active.map((s) => s.seatLabel)).size !== active.length)
        throw new Error('Trùng nhãn ghế giữa các toa. Hãy chỉnh lại sơ đồ ghế.')
      const departureAt = instant(String(data.get('departureAt'))),
        arrivalAt = instant(String(data.get('arrivalAt')))
      if (arrivalAt <= departureAt) throw new Error('Giờ đến phải sau giờ đi.')
      const open = String(data.get('bookingOpenAt') ?? ''),
        close = String(data.get('bookingCloseAt') ?? '')
      if (open && close && instant(close) <= instant(open))
        throw new Error('Giờ đóng bán phải sau giờ mở bán.')
      const fares = classes.map((seatClass) => {
        const raw = prices[seatClass] ?? ''
        if (!/^\d{1,10}(\.\d{1,2})?$/.test(raw) || Number(raw) <= 0)
          throw new Error(`Nhập giá vé hợp lệ cho hạng ${seatClass}.`)
        return {
          originSequence: 1,
          destinationSequence: 2,
          seatClass,
          amount: Number(raw),
        }
      })
      setBusy(true)
      const saved = await adminRequest<Trip>('trips', 'POST', {
        tripCode: String(data.get('tripCode')).trim().toUpperCase(),
        routeId,
        vehicleId,
        originStationId: origin,
        destinationStationId: destination,
        departureAt,
        arrivalAt,
        status: 'SCHEDULED',
        bookingOpenAt: open ? instant(open) : null,
        bookingCloseAt: close ? instant(close) : null,
        fares,
      })
      router.push(`/admin/trips/${saved.id}?created=1`)
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader
        back="/admin/trips"
        title="Tạo chuyến đi"
        description="Một chuyến, một nơi đi và một nơi đến. Ghế của chuyến được lấy tự động từ sơ đồ phương tiện."
      />
      <ResourceState
        loading={loading}
        error={loadError}
        reload={() => setRevision((n) => n + 1)}
      >
        <form onSubmit={submit} className="admin-form-stack">
          {error && <Notice error>{error}</Notice>}{vehicleError && <Notice error>Không cập nhật được danh sách phương tiện: {vehicleError}</Notice>}
          <section className="admin-panel">
            <h2>1. Phương tiện & hành trình</h2>
            <div className="admin-form-grid admin-spaced">
              <Field label="Mã chuyến *">
                <input
                  name="tripCode"
                  required
                  maxLength={40}
                  placeholder="SE1-20261101"
                />
              </Field>
              {initialVehicle ? (
                <div className="admin-field">
                  <span>Phương tiện đã chọn</span>
                  <div className="trip-fixed-vehicle">
                    <strong>
                      {vehicle
                        ? `${vehicle.code} · ${vehicle.name}`
                        : 'Không tìm thấy phương tiện'}
                    </strong>
                    <small>
                      {layoutLoading
                        ? 'Đang tải ghế…'
                        : `${seats.filter((s) => s.active).length} ghế hoạt động`}
                    </small>
                  </div>
                </div>
              ) : (
                <Field label="Phương tiện *" hint="Phương tiện bảo trì hoặc ngừng hoạt động vẫn hiển thị nhưng không thể chọn.">
                  <select
                    required
                    value={vehicleId}
                    onFocus={() => setVehicleRefresh(n => n + 1)}
                    onChange={(e) => setVehicleId(e.target.value)}
                  >
                    <option value="">Chọn phương tiện</option>
                    {vehicles.map((v) => (
                        <option key={v.id} value={v.id} disabled={v.status !== 'ACTIVE'}>
                          {v.code} · {v.name}{v.status !== 'ACTIVE' ? ` — ${label(v.status)}` : ''}
                        </option>
                      ))}
                  </select>
                </Field>
              )}
              <Field
                label="Hành trình (tuyến) *"
                hint="Chọn tuyến phù hợp; chỉ cần nơi đi và nơi đến."
              >
                <select
                  name="routeId"
                  required
                  value={routeId}
                  onChange={(e) => setRouteId(e.target.value)}
                >
                  <option value="">Chọn hành trình</option>
                  {routes
                    .filter(
                      (r) =>
                        !vehicle ||
                        r.transportType ===
                          (vehicle.vehicleType === 'TRAIN' ? 'RAILWAY' : 'BUS'),
                    )
                    .map((r) => (
                      <option key={r.id} value={r.id}>
                        {r.name}
                      </option>
                    ))}
                </select>
              </Field>
            </div>
            {layoutError && (
              <Notice error>
                {layoutError}{' '}
                <button
                  type="button"
                  className="admin-text-link"
                  onClick={() => setRevision((n) => n + 1)}
                >
                  Thử lại
                </button>
              </Notice>
            )}
            <div className="admin-form-grid admin-spaced">
              {[
                ['Nơi đi *', origin, setOrigin],
                ['Nơi đến *', destination, setDestination],
              ].map(([text, value, setValue]) => (
                <Field key={String(text)} label={String(text)}>
                  <select
                    name={
                      text === 'Nơi đi *'
                        ? 'originStationId'
                        : 'destinationStationId'
                    }
                    required
                    value={String(value)}
                    onChange={(e) =>
                      (setValue as (v: string) => void)(e.target.value)
                    }
                  >
                    <option value="">Chọn ga / bến</option>
                    {stations
                      .filter(
                        (s) =>
                          s.stationType === 'MIXED' ||
                          s.stationType === route?.transportType,
                      )
                      .map((s) => (
                        <option key={s.id} value={s.id}>
                          {s.name}
                        </option>
                      ))}
                  </select>
                </Field>
              ))}
            </div>
            <div className="admin-form-grid admin-spaced">
              <Field label="Giờ đi (UTC+7) *">
                <input name="departureAt" type="datetime-local" required />
              </Field>
              <Field label="Giờ đến (UTC+7) *">
                <input name="arrivalAt" type="datetime-local" required />
              </Field>
            </div>
            <p className="admin-quiet admin-spaced">
              Không có điểm dừng trung gian.{' '}
              <Link
                className="admin-text-link"
                href={
                  vehicleId
                    ? `/admin/vehicles/${vehicleId}?tab=sections`
                    : '/admin/vehicles'
                }
              >
                Xem sơ đồ ghế phương tiện ↗
              </Link>
            </p>
          </section>
          <section className="admin-panel">
            <h2>2. Giá vé toàn hành trình</h2>
            <p className="admin-quiet">
              Một giá cho mỗi hạng ghế, từ nơi đi đến nơi đến.
            </p>
            <div className="admin-form-grid admin-spaced">
              {classes.map((c) => (
                <Field key={c} label={`${c} · VNĐ *`}>
                  <input
                    type="number"
                    required
                    min="0.01"
                    max="9999999999.99"
                    step="0.01"
                    value={prices[c] ?? ''}
                    onChange={(e) =>
                      setPrices({ ...prices, [c]: e.target.value })
                    }
                  />
                </Field>
              ))}
            </div>
            {!classes.length && (
              <p className="admin-quiet admin-spaced">
                Chọn phương tiện đã có ghế để thiết lập giá.
              </p>
            )}
          </section>
          <section className="admin-panel">
            <h2>3. Thời gian bán vé</h2>
            <div className="admin-form-grid admin-spaced">
              <Field label="Mở bán (không bắt buộc)">
                <input name="bookingOpenAt" type="datetime-local" />
              </Field>
              <Field label="Đóng bán (không bắt buộc)">
                <input name="bookingCloseAt" type="datetime-local" />
              </Field>
            </div>
            <div className="admin-form-actions">
              <SaveButton busy={busy || layoutLoading}>
                Tạo chuyến & khởi tạo ghế
              </SaveButton>
            </div>
          </section>
        </form>
      </ResourceState>
    </>
  )
}
