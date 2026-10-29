'use client'
import { useState } from 'react'
import Link from 'next/link'
import { Plus } from 'lucide-react'
import type { Route } from '@/lib/admin/types'
import { label } from '@/lib/admin/types'
import {
  Badge,
  PageHeader,
  ResourceState,
  useResource,
} from '@/components/admin/admin-ui'
export default function RoutesPage() {
  const [keyword, setKeyword] = useState('')
  const state = useResource<Route[]>('routes')
  const routes = state.data?.filter((route) =>
    `${route.code} ${route.name}`
      .toLocaleLowerCase('vi')
      .includes(keyword.toLocaleLowerCase('vi')),
  )
  return (
    <>
      <PageHeader
        eyebrow="DỮ LIỆU NỀN"
        title="Tuyến đường"
        description="Quản lý hành trình từ nơi đi đến nơi đến."
        action={
          <Link
            className="admin-btn admin-btn-primary"
            href="/admin/routes/new"
          >
            <Plus size={16} />
            Thêm tuyến
          </Link>
        }
      />
      <div className="admin-filters">
        <input
          aria-label="Tìm tuyến"
          placeholder="Tìm tuyến theo tên hoặc mã…"
          value={keyword}
          onChange={(event) => setKeyword(event.target.value)}
        />
      </div>
      <ResourceState {...state} empty={!routes?.length}>
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>TUYẾN</th>
                <th>LOẠI VẬN TẢI</th>
                <th>TRẠNG THÁI</th>
                <th>THAO TÁC</th>
              </tr>
            </thead>
            <tbody>
              {routes?.map((route) => (
                <tr key={route.id}>
                  <td>
                    <strong>{route.code}</strong>
                    <small>{route.name}</small>
                  </td>
                  <td>{label(route.transportType)}</td>
                  <td>
                    <Badge value={route.isActive ? 'ACTIVE' : 'INACTIVE'} />
                  </td>
                  <td>
                    <Link
                      className="admin-btn"
                      href={`/admin/routes/${route.id}`}
                    >
                      Chi tiết tuyến →
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResourceState>
    </>
  )
}
