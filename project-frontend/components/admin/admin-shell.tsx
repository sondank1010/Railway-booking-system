'use client'
import { useEffect } from 'react'
import { useRouter } from 'next/navigation'
import { useAuth } from '@/components/auth/auth-provider'
import { AdminHeader } from './admin-header'
import { Notice } from './admin-ui'
export function AdminShell({ children }: { children: React.ReactNode }) {
  const { session, error, reload } = useAuth()
  const router = useRouter()
  const allowed =
    session?.status === 'authenticated' && session.user.role === 'ADMIN'
  useEffect(() => {
    if (session && !allowed) router.replace('/admin-login')
  }, [session, allowed, router])
  return (
    <div className="admin-shell">
      <AdminHeader />
      <main className="admin-main">
        {allowed ? (
          children
        ) : (
          <div className="admin-empty">
            {error ? (
              <>
                <Notice error>{error}</Notice>
                <button className="admin-btn" onClick={reload}>
                  Thử lại
                </button>
              </>
            ) : (
              <p>Đang kiểm tra quyền quản trị…</p>
            )}
          </div>
        )}
      </main>
      <footer className="admin-footer">
        <span>RailGo Console</span>
        <span>Quản lý vận hành · Giờ Việt Nam (UTC+7)</span>
      </footer>
    </div>
  )
}
