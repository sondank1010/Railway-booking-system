'use client'
import { use } from 'react'
import type { RouteDetail } from '@/lib/admin/types'
import {
  PageHeader,
  ResourceState,
  useResource,
} from '@/components/admin/admin-ui'
import { RouteEditor } from '@/components/admin/route-editor'
export default function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params)
  const state = useResource<RouteDetail>(`routes/${id}`)
  return (
    <>
      <PageHeader
        back="/admin/routes"
        title={state.data?.name ?? 'Chi tiết tuyến'}
        description="Quản lý thông tin tuyến, nơi đi và nơi đến."
      />
      <ResourceState {...state}>
        {state.data && <RouteEditor route={state.data} />}
      </ResourceState>
    </>
  )
}
