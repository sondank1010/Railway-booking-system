'use client'
import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import Link from 'next/link'
import type { RouteDetail, Station } from '@/lib/admin/types'
import { adminRequest, allPages } from '@/lib/admin/client'
import { Field, Modal, Notice, Options, SaveButton } from './admin-ui'
export function RouteEditor({ route }: { route?: RouteDetail }) {
  const router = useRouter()
  const [stations, setStations] = useState<Station[]>([])
  const [stops, setStops] = useState<string[]>(['', ''])
  const [type, setType] = useState(route?.transportType ?? 'RAILWAY')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [loadError, setLoadError] = useState('')
  const [notice, setNotice] = useState('')
  const [deleting, setDeleting] = useState(false)
  const [revision, setRevision] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    setLoadError('')
    allPages<Station>('stations', undefined, controller.signal)
      .then((values) => {
        if (controller.signal.aborted) return
        setStations(values)
        if (route) {
          const ordered = [...route.stops].sort(
            (a, b) => a.stopSequence - b.stopSequence,
          )
          setStops(
            ordered.length >= 2
              ? [ordered[0], ordered[ordered.length - 1]].map(
                  (stop) =>
                    values.find((station) => station.code === stop.station.code)
                      ?.id ?? '',
                )
              : ['', ''],
          )
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) setLoadError(error.message)
      })
    return () => controller.abort()
  }, [revision, route])
  function stopPayload() {
    if (stops.length < 2 || stops.some((id) => !id))
      throw new Error('Chọn ít nhất hai điểm dừng.')
    if (new Set(stops).size !== stops.length)
      throw new Error('Không chọn trùng ga / bến trên tuyến.')
    return stops.map((stationId, index) => ({
      stationId,
      stopSequence: index + 1,
    }))
  }
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setNotice('')
    const data = new FormData(event.currentTarget)
    try {
      const body = {
        ...Object.fromEntries(data),
        isActive: route ? data.has('isActive') : true,
        ...(!route ? { transportType: type, stops: stopPayload() } : {}),
      }
      const saved = await adminRequest<RouteDetail>(
        route ? `routes/${route.id}` : 'routes',
        route ? 'PATCH' : 'POST',
        body,
      )
      if (route)
        setNotice(
          'Đã lưu thông tin tuyến. Nơi đi và nơi đến được lưu riêng bên dưới.',
        )
      else router.push(`/admin/routes/${saved.id}`)
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  async function saveStops() {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await adminRequest(`routes/${route!.id}/stops`, 'PUT', {
        stops: stopPayload(),
      })
      setNotice('Đã lưu nơi đi và nơi đến.')
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  async function remove() {
    setBusy(true)
    setError('')
    try {
      await adminRequest(`routes/${route!.id}`, 'DELETE')
      router.push('/admin/routes')
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  const stopEditor = (
    <>
      <div className="admin-section-title">
        <h2>Nơi đi & nơi đến</h2>
        <Link className="admin-text-link" href="/admin/stations">
          Quản lý ga / bến ↗
        </Link>
      </div>
      {loadError && (
        <Notice error>
          {loadError}
          <button
            type="button"
            className="admin-text-link"
            onClick={() => setRevision((n) => n + 1)}
          >
            Thử lại
          </button>
        </Notice>
      )}
      <div className="admin-form-grid">
        {stops.map((id, index) => (
          <Field key={index} label={index === 0 ? 'Nơi đi *' : 'Nơi đến *'}>
            <select
              required
              value={id}
              onChange={(e) =>
                setStops(
                  stops.map((v, i) => (i === index ? e.target.value : v)),
                )
              }
            >
              <option value="">Chọn ga / bến</option>
              {stations
                .filter(
                  (s) =>
                    s.id === id ||
                    (s.isActive &&
                      (s.stationType === type || s.stationType === 'MIXED')),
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
    </>
  )

  return (
    <div className="admin-form-stack">
      {error && !deleting && <Notice error>{error}</Notice>}
      {notice && <Notice>{notice}</Notice>}
      <form className="admin-panel" onSubmit={submit}>
        <div className="admin-form-grid">
          <Field label="Mã tuyến *">
            <input
              name="code"
              required
              maxLength={30}
              defaultValue={route?.code}
              placeholder="HNI-SGN"
            />
          </Field>
          <Field label="Tên tuyến *">
            <input
              name="name"
              required
              maxLength={150}
              defaultValue={route?.name}
              placeholder="Hà Nội – Sài Gòn"
            />
          </Field>
          <Field label="Loại vận tải">
            <select
              name="transportType"
              disabled={!!route}
              value={type}
              onChange={(event) => {
                setType(event.target.value)
                if (!route) setStops(['', ''])
              }}
            >
              <Options values={['RAILWAY', 'BUS']} />
            </select>
          </Field>
          <Field label="Mô tả">
            <input
              name="description"
              maxLength={1000}
              defaultValue={route?.description}
            />
          </Field>
          {route ? (
            <label className="admin-check">
              <input
                name="isActive"
                type="checkbox"
                defaultChecked={route.isActive}
              />
              Tuyến hoạt động
            </label>
          ) : (
            <p className="admin-quiet">Tuyến mới mặc định hoạt động.</p>
          )}
        </div>
        {!route && <div className="admin-spaced">{stopEditor}</div>}
        <div className="admin-form-actions">
          {route && (
            <button
              type="button"
              className="admin-btn admin-btn-danger"
              disabled={busy}
              onClick={() => {
                setError('')
                setDeleting(true)
              }}
            >
              Xóa tuyến
            </button>
          )}
          <SaveButton busy={busy}>
            {route ? 'Lưu thông tin tuyến' : 'Tạo tuyến'}
          </SaveButton>
        </div>
      </form>
      {route && (
        <section className="admin-panel">
          {stopEditor}
          <div className="admin-form-actions">
            <button
              type="button"
              className="admin-btn admin-btn-primary"
              disabled={busy}
              onClick={saveStops}
            >
              {busy ? 'Đang lưu…' : 'Lưu nơi đi / nơi đến'}
            </button>
          </div>
        </section>
      )}
      {deleting && (
        <Modal
          title="Xóa tuyến?"
          onClose={() => {
            if (!busy) setDeleting(false)
          }}
        >
          <p className="admin-quiet">
            Tuyến đang được sử dụng có thể không xóa được. Bạn có thể tắt hoạt
            động thay thế.
          </p>
          {error && <Notice error>{error}</Notice>}
          <div className="admin-form-actions">
            <button
              className="admin-btn"
              disabled={busy}
              onClick={() => setDeleting(false)}
            >
              Giữ lại
            </button>
            <button
              className="admin-btn admin-btn-danger"
              disabled={busy}
              onClick={remove}
            >
              Xác nhận xóa
            </button>
          </div>
        </Modal>
      )}
    </div>
  )
}
