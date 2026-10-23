import { BookingLookup } from '@/components/dashboard/booking-lookup'
import { DepartureBoard } from '@/components/dashboard/departure-board'
import { PopularRoutes } from '@/components/dashboard/popular-routes'
import { SearchPanel } from '@/components/dashboard/search-panel'

export default function DashboardPage() {
  return (
    <main>
      <section aria-labelledby="hero-title" className="bg-navy text-navy-foreground">
        <div className="mx-auto w-full max-w-7xl px-4 pt-6 pb-10 sm:px-6 lg:pt-10 lg:pb-14">
          <h1 id="hero-title" className="mb-1 text-3xl font-bold tracking-tight text-balance sm:text-4xl">
            Đặt vé tàu, đi khắp Việt Nam
          </h1>
          <p className="mb-6 text-white/75">
            Tìm chuyến, chọn chỗ ngồi và nhận vé điện tử trong vài phút.
          </p>
          <SearchPanel />
        </div>
      </section>

      <div className="mx-auto flex w-full max-w-7xl flex-col gap-10 px-4 py-10 sm:px-6">
        <div className="grid gap-6 lg:grid-cols-[1fr_22rem]">
          <DepartureBoard />
          <BookingLookup />
        </div>
        <PopularRoutes />
      </div>
    </main>
  )
}
