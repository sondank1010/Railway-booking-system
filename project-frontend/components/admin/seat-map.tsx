'use client'
import type { Seat } from '@/lib/admin/types'
export function SeatMap({
  seats,
  onSelect,
}: {
  seats: Seat[]
  onSelect?: (seat: Seat) => void
}) {
  const positioned = seats.filter((seat) => seat.rowNumber && seat.columnNumber)
  // Compact arbitrary coordinates instead of allocating an unbounded CSS grid.
  const rows = [...new Set(positioned.map((seat) => seat.rowNumber!))].sort(
    (a, b) => a - b,
  )
  const columns = [
    ...new Set(positioned.map((seat) => seat.columnNumber!)),
  ].sort((a, b) => a - b)
  const unplaced = seats.filter((seat) => !seat.rowNumber || !seat.columnNumber)
  const render = (seat: Seat, positioned: boolean) => (
    <button
      type="button"
      key={seat.id}
      className={`admin-seat ${seat.seatClass.trim().toUpperCase() === 'VIP' ? 'is-vip' : ''} ${!seat.active ? 'is-inactive' : seat.seatType === 'BED' ? 'is-bed' : ''}`}
      style={
        positioned
          ? {
              gridRow: rows.indexOf(seat.rowNumber!) + 1,
              gridColumn: columns.indexOf(seat.columnNumber!) + 1,
            }
          : undefined
      }
      onClick={() => onSelect?.(seat)}
      aria-label={`${seat.seatLabel}, ${seat.seatClass}, ${seat.active ? 'hoạt động' : 'ngừng hoạt động'}${positioned ? `, hàng ${seat.rowNumber}, cột ${seat.columnNumber}` : ''}`}
    >
      <strong>{seat.seatLabel}</strong>
      <small>{seat.seatClass}</small>
    </button>
  )
  return (
    <>
      <div className="admin-seat-legend">
        <span>
          <i />
          Ghế ngồi
        </span>
        <span>
          <i className="is-bed" />
          Giường nằm
        </span>
        <span>
          <i className="is-inactive" />
          Ngừng hoạt động
        </span>
      </div>
      {positioned.length > 0 && (
        <div className="admin-seat-map">
          <div
            className="admin-seat-grid"
            style={{ gridTemplateColumns: `repeat(${columns.length},72px)` }}
          >
            {positioned.map((seat) => render(seat, true))}
          </div>
        </div>
      )}
      {unplaced.length > 0 && (
        <div className="admin-seat-map">
          <p className="admin-quiet" style={{ marginBottom: 16 }}>
            Chưa có vị trí hàng / cột
          </p>
          <div className="admin-actions">
            {unplaced.map((seat) => render(seat, false))}
          </div>
        </div>
      )}
    </>
  )
}
