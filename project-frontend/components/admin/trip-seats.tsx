'use client'
import { useState } from 'react'
import { Armchair, BedDouble, RefreshCw } from 'lucide-react'
import { Notice, ResourceState, useResource } from './admin-ui'
interface TripSeat {
  id: string
  sectionCode: string
  seatLabel: string
  seatClass: string | null
  seatType: string
  rowNumber: number | null
  columnNumber: number | null
  status: string
  occupancy: string
}
interface Layout {
  tripId: string
  seats: TripSeat[]
  fares: {
    originSequence: number
    destinationSequence: number
    seatClass: string
    amount: number
  }[]
  stops: { sequence: number; stationName: string }[]
}
const occupancyLabels: Record<string, string> = {
  AVAILABLE: 'Chưa có vé',
  HELD: 'Đang giữ',
  CONFIRMED: 'Đã đặt',
  BLOCKED: 'Bị khóa',
}
const money = (amount: number) =>
  new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(
    amount,
  )
export function TripSeats({ tripId }: { tripId: string }) {
  const state = useResource<Layout>(`trips/${tripId}/seats`)
  const [section, setSection] = useState('')
  const [selected, setSelected] = useState<TripSeat | null>(null)
  const seats = state.data?.seats ?? []
  const sections = [
    ...new Set(seats.map((s) => s.sectionCode || 'Chưa phân toa')),
  ]
  const current = sections.includes(section) ? section : sections[0]
  const shown = seats.filter(
    (s) => (s.sectionCode || 'Chưa phân toa') === current,
  )
  const rows = [
    ...new Set(
      shown
        .filter((s) => s.rowNumber && s.columnNumber)
        .map((s) => s.rowNumber!),
    ),
  ].sort((a, b) => a - b)
  const cols = [
    ...new Set(
      shown
        .filter((s) => s.rowNumber && s.columnNumber)
        .map((s) => s.columnNumber!),
    ),
  ].sort((a, b) => a - b)
  const unplaced = shown.filter((s) => !s.rowNumber || !s.columnNumber)
  const stops = state.data?.stops ?? []
  const origin = stops[0],
    destination = stops[stops.length - 1]
  const fares =
    state.data?.fares.filter(
      (f) =>
        f.originSequence === origin?.sequence &&
        f.destinationSequence === destination?.sequence,
    ) ?? []
  const availability = (seat: TripSeat) =>
    seat.status === 'BLOCKED' ? 'BLOCKED' : seat.occupancy
  function renderSeat(seat: TripSeat, positioned: boolean) {
    return (
      <button
        key={seat.id}
        className={`visual-cell has-seat ${seat.seatClass?.toUpperCase() === 'VIP' ? 'is-vip' : ''} ${seat.status === 'BLOCKED' ? 'is-inactive' : ''} ${selected?.id === seat.id ? 'is-moving' : ''}`}
        style={
          positioned
            ? {
                gridRow: rows.indexOf(seat.rowNumber!) + 1,
                gridColumn: seat.columnNumber!,
              }
            : undefined
        }
        onClick={() => setSelected(seat)}
        aria-label={`${seat.seatLabel}, ${seat.seatClass ?? 'Chưa rõ hạng'}, ${occupancyLabels[availability(seat)]}`}
        aria-pressed={selected?.id === seat.id}
      >
        {seat.seatType === 'BED' ? (
          <BedDouble size={19} />
        ) : (
          <Armchair size={19} />
        )}
        <strong>{seat.seatLabel}</strong>
        <small>{seat.seatClass ?? 'Chưa rõ hạng'}</small>
        <span
          className={`trip-seat-occupancy occupancy-${availability(seat).toLowerCase()}`}
        >
          {occupancyLabels[availability(seat)]}
        </span>
      </button>
    )
  }
  return (
    <section className="admin-panel">
      <div className="admin-section-title">
        <div>
          <h2>Ghế trong chuyến</h2>
          <p className="admin-quiet">
            {origin && destination
              ? `${origin.stationName} → ${destination.stationName}`
              : 'Sơ đồ ghế thực tế của chuyến'}
          </p>
        </div>
        <button
          className="admin-btn"
          onClick={() => {
            setSelected(null)
            state.reload()
          }}
        >
          <RefreshCw size={15} />
          Cập nhật
        </button>
      </div>
      <ResourceState
        {...state}
        empty={!seats.length}
        emptyText="Chuyến chưa có ghế được khởi tạo."
      >
        <div className="admin-summary">
          {[
            ['Tổng ghế', seats.length],
            [
              'Chưa có vé',
              seats.filter((s) => availability(s) === 'AVAILABLE').length,
            ],
            ['Đang giữ', seats.filter((s) => s.occupancy === 'HELD').length],
            ['Đã đặt', seats.filter((s) => s.occupancy === 'CONFIRMED').length],
            ['Bị khóa', seats.filter((s) => s.status === 'BLOCKED').length],
          ].map(([text, count]) => (
            <div key={text}>
              <small>{text}</small>
              <strong>{count}</strong>
            </div>
          ))}
        </div>
        <div className="trip-fare-cards">
          {fares.map((f) => (
            <div
              key={f.seatClass}
              className={f.seatClass.toUpperCase() === 'VIP' ? 'is-vip' : ''}
            >
              <strong>{f.seatClass}</strong>
              <span>{money(f.amount)}</span>
              <small>Giá toàn hành trình / ghế</small>
            </div>
          ))}
        </div>
        {stops.length > 2 && (
          <Notice>
            Chuyến cũ có nhiều chặng. “Đã đặt / Đang giữ” nghĩa là ghế có vé
            trên ít nhất một chặng, không phải đã bán toàn hành trình.
          </Notice>
        )}
        <div className="admin-tabs" aria-label="Chọn toa">
          {sections.map((code) => (
            <button
              key={code}
              aria-selected={current === code}
              onClick={() => {
                setSection(code)
                setSelected(null)
              }}
            >
              {code} ·{' '}
              {
                seats.filter((s) => (s.sectionCode || 'Chưa phân toa') === code)
                  .length
              }{' '}
              ghế
            </button>
          ))}
        </div>
        <p className="admin-quiet">
          VIP màu đỏ · STANDARD màu xanh. Bấm ghế để xem giá và tình trạng. Đây
          là sơ đồ của chuyến, không chỉnh sửa ghế mẫu tại đây.
        </p>
        <div className="trip-seat-layout">
          <div className="visual-board-wrap">
            <div
              className="visual-board trip-seat-board"
              style={{
                gridTemplateColumns: `repeat(${Math.min(100, Math.max(1, ...cols))},76px)`,
              }}
            >
              {shown
                .filter((s) => s.rowNumber && s.columnNumber)
                .map((s) => renderSeat(s, true))}
            </div>
            {unplaced.length > 0 && (
              <>
                <p className="admin-quiet admin-spaced">
                  Ghế chưa có vị trí trong dữ liệu cũ
                </p>
                <div className="admin-actions admin-spaced">
                  {unplaced.map((s) => renderSeat(s, false))}
                </div>
              </>
            )}
          </div>
          <aside className="trip-seat-inspector">
            {selected ? (
              <>
                <h3>{selected.seatLabel}</h3>
                <dl>
                  <dt>Toa</dt>
                  <dd>{selected.sectionCode}</dd>
                  <dt>Hạng ghế</dt>
                  <dd>{selected.seatClass ?? 'Chưa có dữ liệu'}</dd>
                  <dt>Loại</dt>
                  <dd>
                    {selected.seatType === 'BED' ? 'Giường nằm' : 'Ghế ngồi'}
                  </dd>
                  <dt>Vị trí</dt>
                  <dd>
                    Hàng {selected.rowNumber ?? '—'} · Cột{' '}
                    {selected.columnNumber ?? '—'}
                  </dd>
                  <dt>Tình trạng vé</dt>
                  <dd>{occupancyLabels[selected.occupancy]}</dd>
                  <dt>Vận hành</dt>
                  <dd>
                    {selected.status === 'BLOCKED' ? 'Bị khóa' : 'Hoạt động'}
                  </dd>
                  <dt>Giá toàn hành trình</dt>
                  <dd>
                    {fares.find((f) => f.seatClass === selected.seatClass)
                      ? money(
                          fares.find((f) => f.seatClass === selected.seatClass)!
                            .amount,
                        )
                      : 'Chưa cấu hình giá'}
                  </dd>
                </dl>
              </>
            ) : (
              <p className="admin-quiet">Chọn một ghế để xem chi tiết.</p>
            )}
          </aside>
        </div>
      </ResourceState>
    </section>
  )
}
