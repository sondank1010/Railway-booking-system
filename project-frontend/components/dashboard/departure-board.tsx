import { DEPARTURES, DEPARTURE_STATUS_LABEL, type DepartureStatus } from '@/lib/sample-data'
import { cn } from '@/lib/utils'

const STATUS_STYLES: Record<DepartureStatus, string> = {
  'on-time': 'bg-success-soft text-success',
  delayed: 'bg-warning-soft text-warning',
  boarding: 'bg-primary-soft text-primary',
  departed: 'bg-muted text-muted-foreground',
}

export function DepartureBoard() {
  return (
    <section
      id="lich-trinh"
      aria-labelledby="departure-board-title"
      className="scroll-mt-4 rounded-xl border bg-card"
    >
      <div className="flex flex-wrap items-baseline justify-between gap-2 border-b px-5 py-4">
        <div>
          <h2 id="departure-board-title" className="text-lg font-bold">
            Bảng giờ tàu · Ga Hà Nội
          </h2>
          <p className="text-sm text-muted-foreground">Các chuyến khởi hành trong ngày</p>
        </div>
        <span className="text-xs text-muted-foreground">Dữ liệu minh họa</span>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b text-xs text-muted-foreground">
              <th scope="col" className="px-5 py-2.5 font-medium">Giờ chạy</th>
              <th scope="col" className="px-3 py-2.5 font-medium">Mác tàu</th>
              <th scope="col" className="px-3 py-2.5 font-medium">Ga đến</th>
              <th scope="col" className="hidden px-3 py-2.5 font-medium sm:table-cell">Sân ga</th>
              <th scope="col" className="px-5 py-2.5 text-right font-medium">Trạng thái</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {DEPARTURES.map((departure) => (
              <tr key={departure.train} className="hover:bg-muted/60">
                <td className="px-5 py-3 text-base font-bold tabular-nums">{departure.time}</td>
                <td className="px-3 py-3">
                  <span className="rounded-md bg-navy px-2 py-0.5 text-xs font-bold text-navy-foreground">
                    {departure.train}
                  </span>
                </td>
                <td className="px-3 py-3 font-medium">{departure.destination}</td>
                <td className="hidden px-3 py-3 text-muted-foreground sm:table-cell">
                  Sân {departure.platform}
                </td>
                <td className="px-5 py-3 text-right">
                  <span
                    className={cn(
                      'inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold whitespace-nowrap',
                      STATUS_STYLES[departure.status],
                    )}
                  >
                    {DEPARTURE_STATUS_LABEL[departure.status]}
                    {departure.note ? ` ${departure.note}` : ''}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  )
}
