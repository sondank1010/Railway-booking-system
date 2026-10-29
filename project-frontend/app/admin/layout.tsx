import type { Metadata } from 'next'
import { Suspense } from 'react'
import { AdminShell } from '@/components/admin/admin-shell'
import './admin.css'

export const metadata: Metadata = {
  title: 'Hệ thống Quản trị RailGo',
  description: 'Quản lý phương tiện, ghế mẫu, tuyến và chuyến đi RailGo.',
}

export default function AdminLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <Suspense
      fallback={
        <div className="admin-shell">
          <div className="admin-empty">Đang tải không gian quản trị…</div>
        </div>
      }
    >
      <AdminShell>{children}</AdminShell>
    </Suspense>
  )
}
