'use client'
import { useEffect, useState } from 'react'
import Link from 'next/link'
import { Plus } from 'lucide-react'
import type { Page, Trip, Route, Vehicle } from '@/lib/admin/types'
import { allPages, displayDate } from '@/lib/admin/client'
import {
  Badge,
  Notice,
  Options,
  PageHeader,
  Pagination,
  ResourceState,
  useResource,
} from '@/components/admin/admin-ui'
export default function TripsPage() {
  const [filters, setFilters] = useState({
    trip_code: '',
    route_id: '',
    vehicle_id: '',
    status: '',
    departure_from: '',
    departure_to: '',
    sort: 'departureAt,desc',
  })
  const [query, setQuery] = useState(filters)
  const [page, setPage] = useState(0)
  const routeOptions = useResource<Route[]>('routes')
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [optionError, setOptionError] = useState('')
  const [revision, setRevision] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    setOptionError('')
    allPages<Vehicle>('vehicles', undefined, controller.signal)
      .then((values) => {
        if (!controller.signal.aborted) setVehicles(values)
      })
      .catch((error) => {
        if (!controller.signal.aborted) setOptionError(error.message)
      })
    return () => controller.abort()
  }, [revision])
  const params = new URLSearchParams({
    page: String(page),
    size: '12',
    ...Object.fromEntries(
      Object.entries(query)
        .filter(([, value]) => value)
        .map(([key, value]) => [
          key,
          key === 'departure_from'
            ? `${value}T00:00:00+07:00`
            : key === 'departure_to'
              ? `${value}T23:59:59.999999+07:00`
              : value,
        ]),
    ),
  })
  const state = useResource<Page<Trip>>(`trips?${params}`)
  return (
    <>
      <PageHeader
        eyebrow="ĐIỀU PHỐI VẬN HÀNH"
        title="Chuyến đi"
        description="Lịch khởi hành, thời gian mở bán và trạng thái vận hành của từng chuyến."
        action={
          <Link className="admin-btn admin-btn-primary" href="/admin/trips/new">
            <Plus size={16} />
            Tạo chuyến đi
          </Link>
        }
      />
      {(routeOptions.error || optionError) && (
        <Notice error>
          Chưa tải được bộ lọc tuyến / phương tiện.{' '}
          <button
            className="admin-text-link"
            onClick={() => {
              routeOptions.reload()
              setRevision((value) => value + 1)
            }}
          >
            Thử lại
          </button>
        </Notice>
      )}
      <form
        className="admin-filters"
        onSubmit={(event) => {
          event.preventDefault()
          setPage(0)
          setQuery({ ...filters })
        }}
      >
        <input
          aria-label="Mã chuyến"
          placeholder="Tìm theo mã chuyến…"
          value={filters.trip_code}
          onChange={(event) =>
            setFilters({ ...filters, trip_code: event.target.value })
          }
        />
        <select
          aria-label="Tuyến"
          value={filters.route_id}
          onChange={(event) =>
            setFilters({ ...filters, route_id: event.target.value })
          }
        >
          <option value="">Tất cả tuyến</option>
          {routeOptions.data?.map((route) => (
            <option key={route.id} value={route.id}>
              {route.code}
            </option>
          ))}
        </select>
        <select
          aria-label="Phương tiện"
          value={filters.vehicle_id}
          onChange={(event) =>
            setFilters({ ...filters, vehicle_id: event.target.value })
          }
        >
          <option value="">Tất cả phương tiện</option>
          {vehicles.map((vehicle) => (
            <option key={vehicle.id} value={vehicle.id}>
              {vehicle.code}
            </option>
          ))}
        </select>
        <select
          aria-label="Trạng thái chuyến"
          value={filters.status}
          onChange={(event) =>
            setFilters({ ...filters, status: event.target.value })
          }
        >
          <option value="">Tất cả trạng thái</option>
          <Options
            values={[
              'SCHEDULED',
              'BOARDING',
              'DEPARTED',
              'ARRIVED',
              'CANCELLED',
            ]}
          />
        </select>
        <input
          type="date"
          aria-label="Khởi hành từ ngày"
          value={filters.departure_from}
          onChange={(event) =>
            setFilters({ ...filters, departure_from: event.target.value })
          }
        />
        <input
          type="date"
          aria-label="Khởi hành đến ngày"
          min={filters.departure_from}
          value={filters.departure_to}
          onChange={(event) =>
            setFilters({ ...filters, departure_to: event.target.value })
          }
        />
        <select
          aria-label="Sắp xếp chuyến"
          value={filters.sort}
          onChange={(event) =>
            setFilters({ ...filters, sort: event.target.value })
          }
        >
          <option value="departureAt,desc">Khởi hành mới nhất</option>
          <option value="departureAt,asc">Khởi hành sớm nhất</option>
        </select>
        <button className="admin-btn">Áp dụng</button>
      </form>
      <ResourceState {...state} empty={!state.data?.content.length}>
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>MÃ CHUYẾN</th>
                <th>KHỞI HÀNH</th>
                <th>ĐẾN NƠI</th>
                <th>TRẠNG THÁI</th>
                <th>THAO TÁC</th>
              </tr>
            </thead>
            <tbody>
              {state.data?.content.map((trip) => (
                <tr key={trip.id}>
                  <td>
                    <strong>{trip.tripCode}</strong>
                  </td>
                  <td>{displayDate(trip.departureAt)}</td>
                  <td>{displayDate(trip.arrivalAt)}</td>
                  <td>
                    <Badge value={trip.status} />
                  </td>
                  <td>
                    <Link
                      className="admin-btn"
                      href={`/admin/trips/${trip.id}`}
                    >
                      Chi tiết chuyến →
                    </Link>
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
    </>
  )
}
