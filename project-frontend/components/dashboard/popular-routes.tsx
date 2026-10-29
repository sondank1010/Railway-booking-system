import { ArrowRight, Clock, Route } from 'lucide-react'
import Link from 'next/link'
import { POPULAR_ROUTES } from '@/lib/sample-data'

export function PopularRoutes() {
  return (
    <section id="tuyen-pho-bien" aria-labelledby="routes-title" className="scroll-mt-4">
      <div className="mb-4 flex items-end justify-between gap-4">
        <div>
          <h2 id="routes-title" className="text-xl font-bold">
            Tuyến phổ biến
          </h2>
          <p className="text-sm text-muted-foreground">Giá tham khảo cho ghế ngồi mềm điều hòa</p>
        </div>
        <Link href="#" className="text-sm font-semibold text-primary hover:underline">
          Xem tất cả tuyến
        </Link>
      </div>

      <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {POPULAR_ROUTES.map((route) => (
          <li key={`${route.from}-${route.to}`}>
            <Link
              href="#"
              className="group flex h-full flex-col gap-4 rounded-xl border bg-card p-5 transition-colors hover:border-primary"
            >
              <div className="flex items-center gap-2 text-lg font-bold">
                <span>{route.from}</span>
                <ArrowRight className="size-4 text-muted-foreground" aria-hidden="true" />
                <span>{route.to}</span>
              </div>

              <dl className="flex flex-wrap gap-x-5 gap-y-1.5 text-sm text-muted-foreground">
                <div className="flex items-center gap-1.5">
                  <Clock className="size-4" aria-hidden="true" />
                  <dt className="sr-only">Thời gian</dt>
                  <dd>{route.duration}</dd>
                </div>
                <div className="flex items-center gap-1.5">
                  <Route className="size-4" aria-hidden="true" />
                  <dt className="sr-only">Quãng đường</dt>
                  <dd>{route.distance}</dd>
                </div>
              </dl>

              <div className="mt-auto flex items-end justify-between border-t pt-4">
                <span className="text-xs text-muted-foreground">{route.trips}</span>
                <span className="text-right">
                  <span className="block text-xs text-muted-foreground">Từ</span>
                  <span className="text-lg font-bold text-primary">{route.price}</span>
                </span>
              </div>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
