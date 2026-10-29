'use client'
import { useState } from 'react'
import Link from 'next/link'
import { Plus } from 'lucide-react'
import type { Page, Vehicle } from '@/lib/admin/types'
import { label } from '@/lib/admin/types'
import {
  Badge,
  Options,
  PageHeader,
  Pagination,
  ResourceState,
  useResource,
} from '@/components/admin/admin-ui'
export default function VehiclesPage() {
  const [filters, setFilters] = useState({
    keyword: '',
    vehicleType: '',
    status: '',
    sort: 'code,asc',
  })
  const [query, setQuery] = useState(filters)
  const [page, setPage] = useState(0)
  const params = new URLSearchParams({
    page: String(page),
    size: '12',
    ...Object.fromEntries(Object.entries(query).filter(([, value]) => value)),
  })
  const state = useResource<Page<Vehicle>>(`vehicles?${params}`)
  return (
    <>
      <PageHeader
        eyebrow="ĐỘI PHƯƠNG TIỆN"
        title="Phương tiện"
        description="Quản lý tàu, xe khách và cấu hình ghế mẫu trước khi đưa vào lịch chạy."
        action={
          <Link
            href="/admin/vehicles/new"
            className="admin-btn admin-btn-primary"
          >
            <Plus size={16} />
            Thêm phương tiện
          </Link>
        }
      />
      <form
        className="admin-filters"
        onSubmit={(event) => {
          event.preventDefault()
          setPage(0)
          setQuery({ ...filters })
        }}
      >
        <input
          aria-label="Tìm phương tiện"
          placeholder="Tìm theo tên, mã, đơn vị vận hành…"
          value={filters.keyword}
          onChange={(event) =>
            setFilters({ ...filters, keyword: event.target.value })
          }
        />
        <select
          aria-label="Loại phương tiện"
          value={filters.vehicleType}
          onChange={(event) =>
            setFilters({ ...filters, vehicleType: event.target.value })
          }
        >
          <option value="">Tất cả phương tiện</option>
          <Options values={['TRAIN', 'BUS']} />
        </select>
        <select
          aria-label="Trạng thái"
          value={filters.status}
          onChange={(event) =>
            setFilters({ ...filters, status: event.target.value })
          }
        >
          <option value="">Tất cả trạng thái</option>
          <Options values={['ACTIVE', 'MAINTENANCE', 'INACTIVE']} />
        </select>
        <select
          aria-label="Sắp xếp"
          value={filters.sort}
          onChange={(event) =>
            setFilters({ ...filters, sort: event.target.value })
          }
        >
          <option value="code,asc">Mã A → Z</option>
          <option value="code,desc">Mã Z → A</option>
        </select>
        <button className="admin-btn" type="submit">
          Áp dụng
        </button>
      </form>
      <ResourceState
        {...state}
        empty={!state.data?.content.length}
        emptyText="Chưa có phương tiện phù hợp. Thêm phương tiện hoặc đổi bộ lọc."
      >
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>PHƯƠNG TIỆN</th>
                <th>LOẠI</th>
                <th>ĐƠN VỊ VẬN HÀNH</th>
                <th>TRẠNG THÁI</th>
                <th>CẤU HÌNH</th>
              </tr>
            </thead>
            <tbody>
              {state.data?.content.map((vehicle) => (
                <tr key={vehicle.id}>
                  <td>
                    <Link
                      className="admin-text-link"
                      href={`/admin/vehicles/${vehicle.id}`}
                    >
                      <strong>{vehicle.code}</strong>
                    </Link>
                    <small>{vehicle.name}</small>
                  </td>
                  <td>{label(vehicle.vehicleType)}</td>
                  <td>{vehicle.operator}</td>
                  <td>
                    <Badge value={vehicle.status} />
                  </td>
                  <td>
                    <Link
                      className="admin-btn"
                      href={`/admin/vehicles/${vehicle.id}?tab=sections`}
                    >
                      Toa & ghế mẫu →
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
