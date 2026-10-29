'use client'
import { useState } from 'react'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import type { Page, Station } from '@/lib/admin/types'
import { label } from '@/lib/admin/types'
import { adminRequest } from '@/lib/admin/client'
import {
  Badge,
  Field,
  Modal,
  Notice,
  Options,
  PageHeader,
  Pagination,
  ResourceState,
  SaveButton,
  useResource,
} from '@/components/admin/admin-ui'
export default function StationsPage() {
  const [keyword, setKeyword] = useState('')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [editor, setEditor] = useState<Station | 'new' | null>(null)
  const [deleting, setDeleting] = useState<Station | null>(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)
  const state = useResource<Page<Station>>(
    `stations?${new URLSearchParams({ keyword: query, page: String(page), size: '12', sort: 'code,asc' })}`,
  )
  async function remove() {
    if (!deleting) return
    setBusy(true)
    setError('')
    try {
      await adminRequest(`stations/${deleting.id}`, 'DELETE')
      setDeleting(null)
      setPage(0)
      state.reload()
      setNotice('Đã xóa ga / bến.')
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader
        eyebrow="DỮ LIỆU NỀN"
        title="Ga & bến xe"
        description="Các điểm đón, trả khách được sử dụng để xây dựng tuyến và lịch trình."
        action={
          <button
            className="admin-btn admin-btn-primary"
            onClick={() => setEditor('new')}
          >
            <Plus size={16} />
            Thêm ga / bến
          </button>
        }
      />
      {notice && <Notice>{notice}</Notice>}
      <form
        className="admin-filters"
        onSubmit={(event) => {
          event.preventDefault()
          setPage(0)
          setQuery(keyword)
        }}
      >
        <input
          aria-label="Tìm ga bến"
          value={keyword}
          onChange={(event) => setKeyword(event.target.value)}
          placeholder="Tìm ga / bến theo tên hoặc mã…"
        />
        <button className="admin-btn">Tìm kiếm</button>
      </form>
      <ResourceState {...state} empty={!state.data?.content.length}>
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>GA / BẾN</th>
                <th>LOẠI</th>
                <th>THÀNH PHỐ</th>
                <th>TRẠNG THÁI</th>
                <th>THAO TÁC</th>
              </tr>
            </thead>
            <tbody>
              {state.data?.content.map((station) => (
                <tr key={station.id}>
                  <td>
                    <strong>
                      {station.code} · {station.name}
                    </strong>
                    <small>{station.address}</small>
                  </td>
                  <td>{label(station.stationType)}</td>
                  <td>{station.city}</td>
                  <td>
                    <Badge value={station.isActive ? 'ACTIVE' : 'INACTIVE'} />
                  </td>
                  <td>
                    <div className="admin-actions">
                      <button
                        className="admin-icon-btn"
                        aria-label={`Sửa ${station.code}`}
                        onClick={() => setEditor(station)}
                      >
                        <Pencil size={15} />
                      </button>
                      <button
                        className="admin-icon-btn"
                        aria-label={`Xóa ${station.code}`}
                        onClick={() => {
                          setError('')
                          setDeleting(station)
                        }}
                      >
                        <Trash2 size={15} />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResourceState>
      {state.data && (
        <Pagination
          page={page}
          total={state.data.totalElements}
          totalPages={state.data.totalPages}
          onChange={setPage}
        />
      )}
      {editor && (
        <StationEditor
          station={editor === 'new' ? undefined : editor}
          onClose={() => setEditor(null)}
          onSaved={() => {
            setEditor(null)
            setNotice('Đã lưu ga / bến.')
            state.reload()
          }}
        />
      )}
      {deleting && (
        <Modal
          title={`Xóa ${deleting.code}?`}
          onClose={() => {
            if (!busy) setDeleting(null)
          }}
        >
          <p className="admin-quiet">
            Ga / bến đang được tuyến hoặc chuyến sử dụng có thể không xóa được.
            Bạn có thể sửa trạng thái thành ngừng hoạt động.
          </p>
          {error && <Notice error>{error}</Notice>}
          <div className="admin-form-actions">
            <button
              className="admin-btn"
              disabled={busy}
              onClick={() => setDeleting(null)}
            >
              Giữ lại
            </button>
            <button
              className="admin-btn admin-btn-danger"
              disabled={busy}
              onClick={remove}
            >
              {busy ? 'Đang xóa…' : 'Xác nhận xóa'}
            </button>
          </div>
        </Modal>
      )}
    </>
  )
}
function StationEditor({
  station,
  onClose,
  onSaved,
}: {
  station?: Station
  onClose: () => void
  onSaved: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    const data = new FormData(event.currentTarget)
    try {
      await adminRequest(
        station ? `stations/${station.id}` : 'stations',
        station ? 'PATCH' : 'POST',
        { ...Object.fromEntries(data), isActive: data.has('isActive') },
      )
      onSaved()
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <Modal
      title={station ? 'Chỉnh sửa ga / bến' : 'Thêm ga / bến'}
      onClose={() => {
        if (!busy) onClose()
      }}
    >
      <form onSubmit={submit}>
        {error && <Notice error>{error}</Notice>}
        <div className="admin-form-grid">
          <Field label="Mã ga / bến *">
            <input
              required
              name="code"
              maxLength={30}
              defaultValue={station?.code}
              placeholder="HNI"
            />
          </Field>
          <Field label="Tên ga / bến *">
            <input
              required
              name="name"
              maxLength={150}
              defaultValue={station?.name}
              placeholder="Ga Hà Nội"
            />
          </Field>
          <Field label="Loại *">
            <select
              name="stationType"
              defaultValue={station?.stationType ?? 'RAILWAY'}
            >
              <Options values={['RAILWAY', 'BUS', 'MIXED']} />
            </select>
          </Field>
          <Field label="Thành phố *">
            <input
              required
              name="city"
              maxLength={100}
              defaultValue={station?.city}
            />
          </Field>
          <Field label="Địa chỉ">
            <input
              name="address"
              maxLength={255}
              defaultValue={station?.address}
            />
          </Field>
          <label className="admin-check">
            <input
              type="checkbox"
              name="isActive"
              defaultChecked={station?.isActive ?? true}
            />
            Đang hoạt động
          </label>
        </div>
        <div className="admin-form-actions">
          <button
            type="button"
            className="admin-btn"
            disabled={busy}
            onClick={onClose}
          >
            Hủy
          </button>
          <SaveButton busy={busy} />
        </div>
      </form>
    </Modal>
  )
}
