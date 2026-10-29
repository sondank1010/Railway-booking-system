import { backend, BackendError } from '@/lib/auth/server'
import type { Trip, Route } from '@/lib/departures'

export async function GET(request: Request) {
  const query = new URL(request.url).searchParams
  const page = query.get('page') ?? '0'
  const date = query.get('date') ?? ''
  if (!/^\d{1,5}$/.test(page) || (date !== '' && (!/^\d{4}-\d{2}-\d{2}$/.test(date) || Number.isNaN(Date.parse(date))))) {
    return Response.json({ message: 'Ngày hoặc trang không hợp lệ.' }, { status: 400 })
  }
  const params = new URLSearchParams({
    page, size: '100', sort: 'departureAt,asc',
  })
  if (date) {
    params.set('departure_from', `${date}T00:00:00+07:00`)
    params.set('departure_to', `${date}T23:59:59.999999+07:00`)
  }
  try {
    const [trips, routes] = await Promise.all([
      backend<{ content: Trip[]; last: boolean }>(`/trips?${params}`),
      backend<Route[]>('/routes'),
    ])
    return Response.json({ trips: trips.content, routes, last: trips.last }, { headers: { 'Cache-Control': 'no-store' } })
  } catch (error) {
    return Response.json({ message: 'Không tải được lịch chuyến. Vui lòng thử lại.' }, {
      status: error instanceof BackendError ? error.status : 500,
      headers: { 'Cache-Control': 'no-store' },
    })
  }
}
