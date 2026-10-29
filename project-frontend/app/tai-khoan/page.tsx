'use client'

import { ArrowLeft, CheckCircle2, IdCard, LogOut, Mail, Phone, RefreshCw, Shield, User } from 'lucide-react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { useEffect, useState } from 'react'
import { useAuth } from '@/components/auth/auth-provider'
import { Button, buttonVariants } from '@/components/ui/button'
import { getMe, errorMessage } from '@/lib/auth/client'
import type { AppUser } from '@/lib/auth/types'
import { cn } from '@/lib/utils'

export default function AccountProfilePage() {
  const router = useRouter()
  const { session, signOut } = useAuth()
  const [profile, setProfile] = useState<AppUser | null>(null)
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [loggingOut, setLoggingOut] = useState(false)

  useEffect(() => {
    if (session?.status === 'guest') {
      router.replace('/dang-nhap')
      return
    }
    if (session?.status !== 'authenticated') return

    let active = true
    getMe()
      .then((data) => {
        if (active) {
          setProfile(data)
          setError(null)
          setLoading(false)
        }
      })
      .catch((err) => {
        if (active) {
          setError(errorMessage(err))
          setLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [session, router])

  async function handleRefresh() {
    setRefreshing(true)
    setError(null)
    try {
      const data = await getMe()
      setProfile(data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setRefreshing(false)
    }
  }

  async function handleLogout() {
    if (loggingOut) return
    setLoggingOut(true)
    try {
      await signOut()
      router.replace('/dang-nhap')
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoggingOut(false)
    }
  }

  const currentUser = profile ?? (session?.status === 'authenticated' ? session.user : null)

  return (
    <div className="min-h-[calc(100vh-4rem)] bg-muted/40 py-8 px-4 sm:px-6">
      <div className="mx-auto max-w-3xl space-y-6">
        {/* Navigation & header */}
        <div className="flex flex-wrap items-center justify-between gap-4">
          <Link
            href="/"
            className="inline-flex items-center gap-2 text-sm font-medium text-muted-foreground transition-colors hover:text-foreground"
          >
            <ArrowLeft className="size-4" />
            <span>Quay lại trang chủ</span>
          </Link>
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              disabled={refreshing || loading}
              onClick={handleRefresh}
              className="gap-1.5"
            >
              <RefreshCw className={cn('size-3.5', refreshing && 'animate-spin')} />
              <span>{refreshing ? 'Đang làm mới…' : 'Refresh thông tin tài khoản'}</span>
            </Button>
            <Button
              variant="destructive"
              size="sm"
              disabled={loggingOut}
              onClick={handleLogout}
              className="gap-1.5"
            >
              <LogOut className="size-3.5" />
              <span>{loggingOut ? 'Đang đăng xuất…' : 'Đăng xuất'}</span>
            </Button>
          </div>
        </div>

        {error && (
          <div className="rounded-xl border border-destructive/20 bg-destructive/10 p-4 text-sm text-destructive" role="alert">
            {error}
          </div>
        )}

        {/* Profile Card */}
        <div className="overflow-hidden rounded-2xl border border-border bg-card shadow-sm">
          {/* Header Banner */}
          <div className="bg-navy p-6 text-navy-foreground sm:p-8">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:gap-6">
              <div className="flex size-20 shrink-0 items-center justify-center rounded-2xl bg-primary text-3xl font-bold text-white shadow-md">
                {(currentUser?.lastName || currentUser?.firstName || 'U').charAt(0).toUpperCase()}
              </div>
              <div className="space-y-1">
                <div className="flex flex-wrap items-center gap-2.5">
                  <h1 className="text-2xl font-bold text-white tracking-tight">
                    {currentUser?.lastName} {currentUser?.firstName}
                  </h1>
                  <span className="inline-flex items-center rounded-md bg-white/15 px-2.5 py-0.5 text-xs font-semibold text-white">
                    {currentUser?.role === 'ADMIN' ? 'Quản trị viên' : 'Hành khách'}
                  </span>
                  <span className="inline-flex items-center gap-1 rounded-md bg-emerald-500/20 px-2 py-0.5 text-xs font-medium text-emerald-300">
                    <CheckCircle2 className="size-3" />
                    {currentUser?.status === 'ACTIVE' ? 'Đang hoạt động' : currentUser?.status}
                  </span>
                </div>
                <p className="text-sm text-white/70">{currentUser?.email}</p>
              </div>
            </div>
          </div>

          {/* Details Section */}
          <div className="p-6 sm:p-8">
            <h2 className="text-base font-semibold text-foreground mb-4 flex items-center gap-2">
              <User className="size-4 text-primary" />
              Thông tin chi tiết tài khoản
            </h2>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="rounded-xl border border-border/80 bg-muted/30 p-4">
                <span className="text-xs font-medium text-muted-foreground">Họ và tên đệm (Last Name)</span>
                <p className="mt-1 text-base font-semibold text-foreground">
                  {currentUser?.lastName || '—'}
                </p>
              </div>

              <div className="rounded-xl border border-border/80 bg-muted/30 p-4">
                <span className="text-xs font-medium text-muted-foreground">Tên (First Name)</span>
                <p className="mt-1 text-base font-semibold text-foreground">
                  {currentUser?.firstName || '—'}
                </p>
              </div>

              <div className="rounded-xl border border-border/80 bg-muted/30 p-4">
                <div className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
                  <Mail className="size-3.5 text-primary" />
                  <span>Email xác thực</span>
                </div>
                <p className="mt-1 text-base font-semibold text-foreground break-all">
                  {currentUser?.email || '—'}
                </p>
              </div>

              <div className="rounded-xl border border-border/80 bg-muted/30 p-4">
                <div className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
                  <Phone className="size-3.5 text-primary" />
                  <span>Số điện thoại</span>
                </div>
                <p className="mt-1 text-base font-semibold text-foreground">
                  {currentUser?.phone || 'Chưa cập nhật'}
                </p>
              </div>

              <div className="rounded-xl border border-border/80 bg-muted/30 p-4">
                <div className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
                  <Shield className="size-3.5 text-primary" />
                  <span>Vai trò hệ thống</span>
                </div>
                <p className="mt-1 text-base font-semibold text-foreground">
                  {currentUser?.role === 'ADMIN' ? 'Quản trị viên (ADMIN)' : 'Người dùng / Hành khách (USER)'}
                </p>
              </div>

              <div className="rounded-xl border border-border/80 bg-muted/30 p-4">
                <div className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
                  <IdCard className="size-3.5 text-primary" />
                  <span>Mã định danh (User ID)</span>
                </div>
                <p className="mt-1 font-mono text-xs text-muted-foreground break-all">
                  {currentUser?.id || '—'}
                </p>
              </div>
            </div>

            {currentUser?.role !== 'ADMIN' && (
              <div className="mt-8 flex flex-wrap items-center justify-between gap-4 border-t border-border pt-6">
                <Link
                  href="/tra-cuu-ve"
                  className={cn(buttonVariants({ variant: 'outline' }), 'gap-2')}
                >
                  Tra cứu vé & Đơn hàng của tôi
                </Link>
                <Link
                  href="/"
                  className={cn(buttonVariants(), 'gap-2')}
                >
                  Tiếp tục đặt vé
                </Link>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
