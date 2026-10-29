'use client'

import { ChevronDown, LogOut, User } from 'lucide-react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { useEffect, useRef, useState } from 'react'
import { Button, buttonVariants } from '@/components/ui/button'
import { errorMessage } from '@/lib/auth/client'
import { cn } from '@/lib/utils'
import { useAuth } from './auth-provider'

export function AccountMenu({ onNavigate }: { onNavigate?: () => void }) {
  const router = useRouter()
  const { session, error, reload, signOut } = useAuth()
  const [pending, setPending] = useState(false)
  const [message, setMessage] = useState<string | null>(null)
  const [isOpen, setIsOpen] = useState(false)
  const closeTimeoutRef = useRef<NodeJS.Timeout | null>(null)
  const menuRef = useRef<HTMLDivElement>(null)

  const handleMouseEnter = () => {
    if (closeTimeoutRef.current) {
      clearTimeout(closeTimeoutRef.current)
      closeTimeoutRef.current = null
    }
    setIsOpen(true)
  }

  const handleMouseLeave = () => {
    closeTimeoutRef.current = setTimeout(() => {
      setIsOpen(false)
    }, 200)
  }

  const toggleDropdown = () => {
    if (closeTimeoutRef.current) {
      clearTimeout(closeTimeoutRef.current)
      closeTimeoutRef.current = null
    }
    setIsOpen((prev) => !prev)
  }

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
        setIsOpen(false)
      }
    }
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') setIsOpen(false)
    }
    document.addEventListener('mousedown', handleClickOutside)
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('mousedown', handleClickOutside)
      document.removeEventListener('keydown', handleKeyDown)
      if (closeTimeoutRef.current) clearTimeout(closeTimeoutRef.current)
    }
  }, [])

  async function handleLogout() {
    if (pending) return
    setPending(true)
    setMessage(null)
    try {
      await signOut()
      setIsOpen(false)
      onNavigate?.()
      router.replace('/dang-nhap')
    } catch (error) {
      setMessage(errorMessage(error))
    } finally {
      setPending(false)
    }
  }

  if (error) {
    return (
      <div className="flex flex-wrap items-center gap-2">
        <Button variant="ghost" className="h-9 text-white" title={error} onClick={() => void reload()}>
          Thử lại kết nối tài khoản
        </Button>
        <Button variant="ghost" className="h-9 text-white" disabled={pending} onClick={handleLogout}>
          Đăng xuất
        </Button>
        {message && <p role="alert" className="w-full text-xs text-warning-soft">{message}</p>}
      </div>
    )
  }

  if (!session) {
    return <span role="status" className="text-sm text-white/75">Đang kiểm tra tài khoản…</span>
  }

  if (session.status === 'guest') {
    return (
      <div className="flex flex-wrap items-center gap-2">
        <Link
          href="/dang-nhap"
          onClick={onNavigate}
          className={cn(buttonVariants({ variant: 'outline' }), 'h-9 border-white/30 bg-transparent px-4 text-white hover:bg-white/10 hover:text-white')}
        >
          Đăng nhập
        </Link>
        <Link
          href="/dang-ky"
          onClick={onNavigate}
          className={cn(buttonVariants(), 'h-9 px-4')}
        >
          Đăng ký
        </Link>
        {message && <p role="alert" className="w-full text-xs text-warning-soft">{message}</p>}
      </div>
    )
  }

  if (session.status === 'profile-required') {
    return (
      <div className="flex flex-wrap items-center gap-2">
        <Link
          href="/hoan-thien-ho-so"
          onClick={onNavigate}
          className="text-sm font-semibold text-white hover:underline"
        >
          Hoàn thiện hồ sơ
        </Link>
        <Button
          variant="ghost"
          disabled={pending}
          onClick={handleLogout}
          className="h-9 px-3 text-white hover:bg-white/10 hover:text-white"
        >
          {pending ? 'Đang đăng xuất…' : 'Đăng xuất'}
        </Button>
        {message && <p role="alert" className="w-full text-xs text-warning-soft">{message}</p>}
      </div>
    )
  }

  // Hiển thị tên gọi / tên sau (firstName), fallback sang lastName
  const topDisplayName = session.user.firstName?.trim() || session.user.lastName?.trim() || 'Tài khoản'
  const initial = topDisplayName.charAt(0).toUpperCase()

  return (
    <div
      ref={menuRef}
      className="relative inline-block text-left"
      onMouseEnter={handleMouseEnter}
      onMouseLeave={handleMouseLeave}
    >
      {/* Top Navbar Trigger */}
      <button
        type="button"
        onClick={toggleDropdown}
        aria-expanded={isOpen}
        aria-haspopup="true"
        aria-label={`Menu tài khoản của ${topDisplayName}`}
        className="group inline-flex h-9 items-center gap-2 rounded-lg px-2 text-sm font-medium text-white transition-colors hover:bg-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/40"
      >
        <span className="flex size-7 shrink-0 items-center justify-center rounded-full bg-primary text-xs font-bold text-white shadow-sm ring-1 ring-white/20">
          {initial}
        </span>
        <span className="max-w-36 truncate font-semibold">
          {topDisplayName}
        </span>
        <ChevronDown
          className={cn(
            'size-3.5 text-white/70 transition-transform duration-200 group-hover:text-white',
            isOpen && 'rotate-180',
          )}
          aria-hidden="true"
        />
      </button>

      {/* Hover / Click Dropdown Menu */}
      {isOpen && (
        <div
          role="menu"
          aria-orientation="vertical"
          tabIndex={-1}
          className="absolute right-0 top-full mt-2 w-72 rounded-xl border border-border bg-card p-2 text-card-foreground shadow-2xl z-50 animate-in fade-in-0 zoom-in-95 duration-150"
        >
          {/* User Profile Summary */}
          <div className="flex items-center gap-3 border-b border-border/80 px-2.5 py-3">
            <div className="flex size-10 shrink-0 items-center justify-center rounded-full bg-primary text-base font-bold text-white shadow-sm">
              {initial}
            </div>
            <div className="flex min-w-0 flex-1 flex-col">
              <span className="truncate text-sm font-bold text-foreground">
                {session.user.lastName} {session.user.firstName}
              </span>
              <span className="truncate text-xs text-muted-foreground" title={session.user.email}>
                {session.user.email}
              </span>
              <div className="mt-1 flex items-center gap-1.5">
                <span className="inline-flex items-center rounded bg-primary-soft px-1.5 py-0.5 text-[10px] font-medium text-primary">
                  {session.user.role === 'ADMIN' ? 'Quản trị viên' : 'Khách hàng'}
                </span>
                <span className="inline-flex items-center rounded bg-emerald-500/10 px-1.5 py-0.5 text-[10px] font-medium text-emerald-600 dark:text-emerald-400">
                  {session.user.status === 'ACTIVE' ? 'Hoạt động' : session.user.status}
                </span>
              </div>
            </div>
          </div>

          {/* Action Links: chỉ có Thông tin tài khoản */}
          <div className="py-1">
            <Link
              href="/tai-khoan"
              onClick={() => {
                setIsOpen(false)
                onNavigate?.()
              }}
              className="flex items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm font-medium text-foreground transition-colors hover:bg-muted"
            >
              <User className="size-4 text-primary shrink-0" />
              <span className="font-medium">Thông tin tài khoản</span>
            </Link>
          </div>

          <div className="my-1 border-t border-border/80" />

          {/* Nút Đăng xuất */}
          <button
            type="button"
            disabled={pending}
            onClick={handleLogout}
            className="flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm font-medium text-destructive transition-colors hover:bg-destructive/10 disabled:opacity-50"
          >
            <LogOut className="size-4 shrink-0" />
            <span>{pending ? 'Đang đăng xuất…' : 'Đăng xuất'}</span>
          </button>

          {message && (
            <p role="alert" className="mt-1 px-2.5 text-xs text-destructive">
              {message}
            </p>
          )}
        </div>
      )}
    </div>
  )
}
