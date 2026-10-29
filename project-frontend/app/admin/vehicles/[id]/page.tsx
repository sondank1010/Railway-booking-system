'use client'
import { use, useState } from 'react'
import Link from 'next/link'
import { useSearchParams } from 'next/navigation'
import type { Vehicle } from '@/lib/admin/types'
import {
  PageHeader,
  ResourceState,
  useResource,
} from '@/components/admin/admin-ui'
import { VehicleDelete } from '@/components/admin/vehicle-delete'
import { VehicleForm } from '@/components/admin/vehicle-form'
import { VehicleSections } from '@/components/admin/vehicle-sections'
export default function VehiclePage({
  params,
}: {
  params: Promise<{ id: string }>
}) {
  const { id } = use(params)
  const search = useSearchParams()
  const [tab, setTab] = useState(
    search.get('tab') === 'sections' ? 'sections' : 'info',
  )
  const state = useResource<Vehicle>(`vehicles/${id}`)
  return (
    <>
      <PageHeader
        back="/admin/vehicles"
        eyebrow="CẤU HÌNH PHƯƠNG TIỆN"
        title={
          state.data
            ? `${state.data.code} · ${state.data.name}`
            : 'Chi tiết phương tiện'
        }
        description="Thông tin phương tiện và ghế mẫu dùng để khởi tạo các chuyến đi."
        action={
          <Link
            href={`/admin/trips/new?vehicle=${id}`}
            className="admin-btn admin-btn-primary"
          >
            Tạo chuyến với phương tiện này →
          </Link>
        }
      />
      <ResourceState {...state}>
        <div
          className="admin-tabs"
          role="tablist"
          aria-label="Cấu hình phương tiện"
        >
          <button
            role="tab"
            aria-selected={tab === 'info'}
            onClick={() => setTab('info')}
          >
            Thông tin phương tiện
          </button>
          <button
            role="tab"
            aria-selected={tab === 'sections'}
            onClick={() => setTab('sections')}
          >
            Toa / khu vực & ghế mẫu
          </button>
        </div>
        {tab === 'info' && state.data ? (
          <div className="admin-form-stack">
            <VehicleForm key={state.data.id} vehicle={state.data} />
            <div className="admin-actions">
              <VehicleDelete id={id} />
            </div>
          </div>
        ) : (
          <VehicleSections vehicleId={id} />
        )}
      </ResourceState>
    </>
  )
}
