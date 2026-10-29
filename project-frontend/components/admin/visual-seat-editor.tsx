'use client'
import { useEffect, useState } from 'react'
import { Armchair, BedDouble, Eraser, Move, Pencil, Trash2 } from 'lucide-react'
import { adminRequest, allPages } from '@/lib/admin/client'
import type { Seat, Section } from '@/lib/admin/types'
import { label } from '@/lib/admin/types'
import { Field, Notice, ResourceState } from './admin-ui'

const seatTypes = ['SEAT', 'BED'] as const // SeatType.java: no other enum values.
const dragKey = 'application/railgo-seat'
function generatedLabel(code: string, row: number, col: number) {
  return `${code.slice(0, 12)}-${String.fromCharCode(64 + row)}${col}`
}
export function VisualSeatEditor({
  section,
  onEdit,
  onDeleted,
}: {
  section: Section
  onEdit: () => void
  onDeleted: () => void
}) {
  const [seats, setSeats] = useState<Seat[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const [rows, setRows] = useState(10)
  const [cols, setCols] = useState(5)
  const [aisle, setAisle] = useState(3)
  const [tool, setTool] = useState('SEAT')
  const [seatClass, setSeatClass] = useState('STANDARD')
  const [customClasses, setCustomClasses] = useState<string[]>([])
  const [classInput, setClassInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [progress, setProgress] = useState('')
  const [moving, setMoving] = useState<string | null>(null)
  const classes = [
    ...new Set([...seats.map((s) => s.seatClass), ...customClasses, seatClass]),
  ]
  useEffect(() => {
    const controller = new AbortController()
    setLoading(true)
    setLoadError('')
    allPages<Seat>(
      `vehicle-sections/${section.id}/seats`,
      'seats',
      controller.signal,
    )
      .then((values) => {
        if (controller.signal.aborted) return
        setSeats(values)
        setRows((n) => Math.max(n, ...values.map((s) => s.rowNumber ?? 1)))
        setCols((n) => Math.max(n, ...values.map((s) => s.columnNumber ?? 1)))
        if (values.length) setSeatClass(values[0].seatClass)
      })
      .catch((e) => {
        if (!controller.signal.aborted) setLoadError(e.message)
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [section.id, revision])
  async function place(
    row: number,
    col: number,
    payload?: { id?: string; seatType?: string; seatClass?: string },
  ) {
    if (busy) return
    const target = seats.find(
      (s) => s.rowNumber === row && s.columnNumber === col,
    )
    const source = payload?.id
      ? seats.find((s) => s.id === payload.id)
      : moving
        ? seats.find((s) => s.id === moving)
        : undefined
    if (source && target && source.id !== target.id) {
      setError('Ô này đã có ghế. Chọn ô trống để di chuyển.')
      return
    }
    setBusy(true)
    setError('')
    setProgress('')
    try {
      if (tool === 'ERASE' && !payload) {
        if (target) {
          await adminRequest(`seats/${target.id}`, 'DELETE')
          setSeats((values) => values.filter((s) => s.id !== target.id))
        }
      } else if (tool === 'MOVE' && !source && !payload) {
        if (target) setMoving(target.id)
      } else {
        const existing = source ?? target
        const body = {
          seatLabel:
            source || !existing
              ? generatedLabel(section.code, row, col)
              : existing.seatLabel,
          seatType:
            payload?.seatType ??
            (source ? source.seatType : tool === 'MOVE' ? 'SEAT' : tool),
          seatClass:
            payload?.seatClass ?? (source ? source.seatClass : seatClass),
          rowNumber: row,
          columnNumber: col,
          [existing ? 'active' : 'isActive']: existing?.active ?? true,
        }
        if (!seatTypes.includes(body.seatType as (typeof seatTypes)[number]))
          body.seatType = existing?.seatType ?? 'SEAT'
        const saved = await adminRequest<Seat>(
          existing
            ? `seats/${existing.id}`
            : `vehicle-sections/${section.id}/seats`,
          existing ? 'PATCH' : 'POST',
          body,
        )
        setSeats((values) => [
          ...values.filter((s) => s.id !== saved.id),
          saved,
        ])
        setMoving(null)
      }
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }
  async function fillEmpty() {
    setBusy(true)
    setError('')
    let count = 0
    try {
      for (let row = 1; row <= rows; row++)
        for (let col = 1; col <= cols; col++) {
          if (
            col === aisle ||
            seats.some((s) => s.rowNumber === row && s.columnNumber === col)
          )
            continue
          setProgress(`Đang tạo ghế ${++count}…`)
          const saved = await adminRequest<Seat>(
            `vehicle-sections/${section.id}/seats`,
            'POST',
            {
              seatLabel: generatedLabel(section.code, row, col),
              seatClass,
              seatType: seatTypes.includes(tool as (typeof seatTypes)[number])
                ? tool
                : 'SEAT',
              rowNumber: row,
              columnNumber: col,
              isActive: true,
            },
          )
          setSeats((values) => [...values, saved])
        }
      setProgress(`Đã thêm ${count} ghế vào các ô trống.`)
    } catch (e) {
      setError(
        `Đã lưu các ghế tạo thành công; dừng tại ô gặp lỗi: ${(e as Error).message}`,
      )
    } finally {
      setBusy(false)
    }
  }
  function drag(event: React.DragEvent, payload: object) {
    event.dataTransfer.setData(dragKey, JSON.stringify(payload))
    event.dataTransfer.effectAllowed = 'copyMove'
  }
  async function removeSection() {
    if (!window.confirm(`Xóa khu vực ${section.name}?`)) return
    setBusy(true)
    setError('')
    try {
      await adminRequest(`vehicle-sections/${section.id}`, 'DELETE')
      onDeleted()
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }
  const unplaced = seats.filter((s) => !s.rowNumber || !s.columnNumber)
  return (
    <section className="admin-panel visual-editor">
      <div className="admin-section-title">
        <div>
          <h2>{section.name}</h2>
          <p className="admin-quiet">
            {seats.length} ghế · Chỉnh sửa trực tiếp trên sơ đồ
          </p>
        </div>
        <div className="admin-actions">
          <button
            className="admin-icon-btn"
            disabled={busy}
            onClick={onEdit}
            aria-label="Sửa khu vực"
          >
            <Pencil size={16} />
          </button>
          <button
            className="admin-icon-btn"
            disabled={busy}
            onClick={removeSection}
            aria-label="Xóa khu vực"
          >
            <Trash2 size={16} />
          </button>
        </div>
      </div>
      <ResourceState
        loading={loading}
        error={loadError}
        reload={() => setRevision((n) => n + 1)}
      >
        {error && <Notice error>{error}</Notice>}
        {progress && (
          <p role="status" className="admin-quiet">
            {progress}
          </p>
        )}
        <div className="visual-tools">
          <div>
            <p className="visual-caption">1. CHỌN HOẶC KÉO LOẠI GHẾ</p>
            <div className="admin-actions">
              {seatTypes.map((type) => (
                <button
                  key={type}
                  disabled={busy}
                  draggable={!busy}
                  onDragStart={(e) => drag(e, { seatType: type, seatClass })}
                  className={`visual-tool ${tool === type ? 'selected' : ''}`}
                  onClick={() => {
                    setTool(type)
                    setMoving(null)
                  }}
                >
                  {type === 'SEAT' ? (
                    <Armchair size={20} />
                  ) : (
                    <BedDouble size={20} />
                  )}{' '}
                  {label(type)}
                </button>
              ))}
              <button
                className={`visual-tool ${tool === 'MOVE' ? 'selected' : ''}`}
                onClick={() => {
                  setTool('MOVE')
                  setMoving(null)
                }}
              >
                <Move size={17} />
                Di chuyển
              </button>
              <button
                className={`visual-tool ${tool === 'ERASE' ? 'selected' : ''}`}
                onClick={() => {
                  setTool('ERASE')
                  setMoving(null)
                }}
              >
                <Eraser size={17} />
                Xóa ghế
              </button>
            </div>
          </div>
          <div>
            <p className="visual-caption">
              2. HẠNG GHẾ · KÉO VÀO GHẾ ĐỂ ÁP DỤNG
            </p>
            <div className="admin-actions">
              {classes.map((value) => (
                <button
                  key={value}
                  disabled={busy}
                  draggable={!busy}
                  onDragStart={(e) => drag(e, { seatClass: value })}
                  className={`visual-class ${value.trim().toUpperCase() === 'VIP' ? 'is-vip' : ''} ${seatClass === value ? 'selected' : ''}`}
                  onClick={() => setSeatClass(value)}
                >
                  {value}
                </button>
              ))}
            </div>
            <form
              className="visual-class-form"
              onSubmit={(e) => {
                e.preventDefault()
                const value = classInput.trim().toUpperCase()
                if (value) {
                  setCustomClasses((v) => [...v, value])
                  setSeatClass(value)
                  setClassInput('')
                }
              }}
            >
              <input
                aria-label="Hạng ghế mới"
                maxLength={20}
                value={classInput}
                onChange={(e) => setClassInput(e.target.value)}
                placeholder="Thêm mã hạng ghế…"
              />
              <button className="admin-btn" disabled={!classInput.trim()}>
                Thêm hạng
              </button>
            </form>
          </div>
        </div>
        <div className="visual-dimensions">
          <Field label="Số hàng">
            <input
              type="number"
              min={Math.max(1, ...seats.map((s) => s.rowNumber ?? 1))}
              max={26}
              value={rows}
              onChange={(e) =>
                setRows(
                  Math.max(
                    Math.max(1, ...seats.map((s) => s.rowNumber ?? 1)),
                    Math.min(26, Number(e.target.value) || 1),
                  ),
                )
              }
            />
          </Field>
          <Field label="Số cột">
            <input
              type="number"
              min={Math.max(1, ...seats.map((s) => s.columnNumber ?? 1))}
              max={12}
              value={cols}
              onChange={(e) =>
                setCols(
                  Math.max(
                    Math.max(1, ...seats.map((s) => s.columnNumber ?? 1)),
                    Math.min(12, Number(e.target.value) || 1),
                  ),
                )
              }
            />
          </Field>
          <Field label="Cột lối đi">
            <select
              value={aisle}
              onChange={(e) => setAisle(Number(e.target.value))}
            >
              <option value={0}>Không có</option>
              {Array.from({ length: cols }, (_, i) => (
                <option key={i} value={i + 1}>
                  Cột {i + 1}
                </option>
              ))}
            </select>
          </Field>
          <button
            className="admin-btn admin-btn-primary"
            disabled={busy || !!loadError}
            onClick={fillEmpty}
          >
            {busy ? 'Đang lưu…' : 'Lấp đầy ô trống'}
          </button>
        </div>
        <p className="admin-quiet">
          {moving
            ? 'Chọn ô trống để chuyển ghế tới.'
            : 'Bấm ô trống để đặt ghế; kéo ghế để di chuyển; kéo hạng ghế vào ghế để đổi hạng.'}{' '}
          Mỗi thao tác được lưu ngay.
        </p>
        <div className="visual-board-wrap">
          <div
            className="visual-board"
            style={{ gridTemplateColumns: `28px repeat(${cols},76px)` }}
          >
            <span />
            {Array.from({ length: cols }, (_, i) => (
              <span className="visual-axis" key={i}>
                {i + 1}
              </span>
            ))}
            {Array.from({ length: rows }, (_, r) => (
              <div className="visual-grid-row" key={r}>
                <span className="visual-axis">
                  {String.fromCharCode(65 + r)}
                </span>
                {Array.from({ length: cols }, (_, c) => {
                  const seat = seats.find(
                    (s) => s.rowNumber === r + 1 && s.columnNumber === c + 1,
                  )
                  return (
                    <button
                      key={c}
                      type="button"
                      disabled={busy}
                      draggable={!!seat && !busy}
                      onDragStart={(e) => seat && drag(e, { id: seat.id })}
                      onDragOver={(e) => {
                        e.preventDefault()
                        e.dataTransfer.dropEffect = 'copy'
                      }}
                      onDrop={(e) => {
                        e.preventDefault()
                        try {
                          const payload = JSON.parse(
                            e.dataTransfer.getData(dragKey),
                          )
                          if (
                            payload.seatClass &&
                            !payload.seatType &&
                            !payload.id &&
                            seat
                          )
                            void place(r + 1, c + 1, {
                              seatClass: payload.seatClass,
                              seatType: seat.seatType,
                            })
                          else void place(r + 1, c + 1, payload)
                        } catch {
                          setError('Không nhận diện được ghế kéo thả.')
                        }
                      }}
                      onClick={() => void place(r + 1, c + 1)}
                      className={`visual-cell ${seat?.seatClass.trim().toUpperCase() === 'VIP' ? 'is-vip' : ''} ${seat ? 'has-seat' : ''} ${seat?.seatType === 'BED' ? 'is-bed' : ''} ${!seat && c + 1 === aisle ? 'is-aisle' : ''} ${seat && !seat.active ? 'is-inactive' : ''} ${moving === seat?.id ? 'is-moving' : ''}`}
                      aria-label={`Hàng ${r + 1} cột ${c + 1}${seat ? `, ${seat.seatLabel}, ${seat.seatClass}` : ', ô trống'}`}
                    >
                      {seat ? (
                        <>
                          {seat.seatType === 'BED' ? (
                            <BedDouble size={19} />
                          ) : (
                            <Armchair size={19} />
                          )}
                          <strong>{seat.seatLabel}</strong>
                          <small>{seat.seatClass}</small>
                        </>
                      ) : c + 1 === aisle ? (
                        <small>Lối đi</small>
                      ) : (
                        <span>+</span>
                      )}
                    </button>
                  )
                })}
              </div>
            ))}
          </div>
        </div>
        {unplaced.length > 0 && (
          <div className="admin-spaced">
            <p className="admin-quiet">Ghế cũ chưa có vị trí — kéo vào lưới:</p>
            <div className="admin-actions">
              {unplaced.map((s) => (
                <button
                  key={s.id}
                  className="visual-tool"
                  draggable
                  onDragStart={(e) => drag(e, { id: s.id })}
                >
                  {s.seatLabel}
                </button>
              ))}
            </div>
          </div>
        )}
      </ResourceState>
    </section>
  )
}
