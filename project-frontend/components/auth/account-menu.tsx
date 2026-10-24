'use client'

import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { useState } from 'react'
import { Button, buttonVariants } from '@/components/ui/button'
import { errorMessage } from '@/lib/auth/client'
import { cn } from '@/lib/utils'
import { useAuth } from './auth-provider'

export function AccountMenu({ onNavigate }: { onNavigate?: () => void }) {
  const router = useRouter()
  const { session, error, reload, signOut } = useAuth()
  const [pending, setPending] = useState(false)
  const [message, setMessage] = useState<string | null>(null)

  async function handleLogout() {
    if (pending) return
    setPending(true)
    setMessage(null)
    try {
      await signOut()
      onNavigate?.()
      router.replace('/dang-nhap')
    } catch (error) {
      setMessage(errorMessage(error))
    } finally {
      setPending(false)
    }
  }

  if (error) {
    return <div className="flex flex-wrap items-center gap-2">
      <Button variant="ghost" className="h-9 text-white" title={error} onClick={() => void reload()}>
        Thử lại kết nối tài khoản
      </Button>
      <Button variant="ghost" className="h-9 text-white" disabled={pending} onClick={handleLogout}>Đăng xuất</Button>
      {message && <p role="alert" className="w-full text-xs text-warning-soft">{message}</p>}
    </div>
  }
  if (!session) return <span role="status" className="text-sm text-white/75">Đang kiểm tra tài khoản…</span>
  if (session.status === 'guest') {
    return <div className="flex flex-wrap items-center gap-2">
      <Link href="/dang-nhap" onClick={onNavigate} className={cn(buttonVariants({ variant: 'outline' }),
        'h-9 border-white/30 bg-transparent px-4 text-white hover:bg-white/10 hover:text-white')}>Đăng nhập</Link>
      <Link href="/dang-ky" onClick={onNavigate} className={cn(buttonVariants(), 'h-9 px-4')}>Đăng ký</Link>
      {message && <p role="alert" className="w-full text-xs text-warning-soft">{message}</p>}
    </div>
  }

  return (
    <div className="flex flex-wrap items-center gap-2">
      {session.status === 'profile-required' ? (
        <Link href="/hoan-thien-ho-so" onClick={onNavigate} className="text-sm font-semibold text-white hover:underline">
          Hoàn thiện hồ sơ
        </Link>
      ) : (
        <span className="max-w-40 truncate text-sm font-medium" title={`${session.user.lastName} ${session.user.firstName}`}>
          {session.user.lastName} {session.user.firstName}
        </span>
      )}
      <Button variant="ghost" disabled={pending} onClick={handleLogout}
        className="h-9 px-3 text-white hover:bg-white/10 hover:text-white">
        {pending ? 'Đang đăng xuất…' : 'Đăng xuất'}
      </Button>
      {message && <p role="alert" className="w-full text-xs text-warning-soft">{message}</p>}
    </div>
  )
}
