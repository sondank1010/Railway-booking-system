'use client'
import { useState } from 'react'
import { Plus } from 'lucide-react'
import type { Page, Section } from '@/lib/admin/types'
import { label } from '@/lib/admin/types'
import { adminRequest } from '@/lib/admin/client'
import {
  Field,
  Modal,
  Notice,
  Options,
  Pagination,
  ResourceState,
  SaveButton,
  useResource,
} from './admin-ui'
import { VisualSeatEditor } from './visual-seat-editor'

export function VehicleSections({ vehicleId }: { vehicleId: string }) {
  const [page, setPage] = useState(0)
  const state = useResource<{ sections: Page<Section> }>(
    `vehicles/${vehicleId}/sections?size=12&page=${page}`,
  )
  const [selected, setSelected] = useState<string>('')
  const [editor, setEditor] = useState<Section | 'new' | null>(null)
  const section =
    state.data?.sections.content.find((item) => item.id === selected) ??
    state.data?.sections.content[0]
  return (
    <>
      <Notice>
        Chọn toa bên trái, rồi kéo ghế vào lưới hoặc bấm vào ô để bố trí. Nhãn
        ghế được tạo tự động theo toa và vị trí.
      </Notice>
      <div className="admin-section-title">
        <h2>Toa & khu vực</h2>
        <button className="admin-btn" onClick={() => setEditor('new')}>
          <Plus size={15} />
          Thêm khu vực
        </button>
      </div>
      <ResourceState
        {...state}
        empty={!state.data?.sections.content.length}
        emptyText="Phương tiện chưa có khu vực. Thêm toa hoặc tầng để bắt đầu cấu hình ghế."
      >
        <div className="admin-detail-grid">
          <aside>
            <div className="admin-section-list">
              {state.data?.sections.content.map((item) => (
                <button
                  key={item.id}
                  aria-pressed={section?.id === item.id}
                  onClick={() => setSelected(item.id)}
                >
                  <strong>
                    {item.code} · {item.name}
                  </strong>
                  <small>
                    {label(item.sectionType)} · Thứ tự {item.displayOrder}
                  </small>
                </button>
              ))}
            </div>
            {state.data && (
              <Pagination
                page={page}
                totalPages={state.data.sections.totalPages}
                total={state.data.sections.totalElements}
                onChange={setPage}
              />
            )}
          </aside>
          {section && (
            <VisualSeatEditor
              key={section.id}
              section={section}
              onEdit={() => setEditor(section)}
              onDeleted={() => {
                setSelected('')
                setPage(0)
                state.reload()
              }}
            />
          )}
        </div>
      </ResourceState>
      {editor && (
        <SectionEditor
          vehicleId={vehicleId}
          section={editor === 'new' ? undefined : editor}
          onClose={() => setEditor(null)}
          onSaved={() => {
            setEditor(null)
            state.reload()
          }}
        />
      )}
    </>
  )
}
function SectionEditor({
  vehicleId,
  section,
  onClose,
  onSaved,
}: {
  vehicleId: string
  section?: Section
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
        section
          ? `vehicle-sections/${section.id}`
          : `vehicles/${vehicleId}/sections`,
        section ? 'PATCH' : 'POST',
        {
          code: data.get('code'),
          name: data.get('name'),
          sectionType: data.get('sectionType'),
          displayOrder: Number(data.get('displayOrder')),
        },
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
      title={section ? 'Sửa khu vực' : 'Thêm toa / tầng / khoang'}
      onClose={() => {
        if (!busy) onClose()
      }}
    >
      <form onSubmit={submit}>
        {error && <Notice error>{error}</Notice>}
        <div className="admin-form-grid">
          <Field label="Mã khu vực *">
            <input
              name="code"
              required
              maxLength={30}
              defaultValue={section?.code}
              placeholder="C01"
            />
          </Field>
          <Field label="Tên khu vực *">
            <input
              name="name"
              required
              maxLength={100}
              defaultValue={section?.name}
              placeholder="Toa số 1"
            />
          </Field>
          <Field label="Loại khu vực">
            <select
              name="sectionType"
              defaultValue={section?.sectionType ?? 'COACH'}
            >
              <Options values={['COACH', 'FLOOR', 'CABIN']} />
            </select>
          </Field>
          <Field label="Thứ tự hiển thị *">
            <input
              name="displayOrder"
              type="number"
              required
              min="1"
              step="1"
              defaultValue={section?.displayOrder ?? 1}
            />
          </Field>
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
