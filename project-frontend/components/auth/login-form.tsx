'use client'

import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { useEffect, useState } from 'react'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Label } from '@/components/ui/label'
import { errorMessage } from '@/lib/auth/client'
import { useAuth } from './auth-provider'
import { FormField } from './form-field'

interface LoginFormProps {
  redirectAdminTo?: string
  isAdminMode?: boolean
}

export function LoginForm({ redirectAdminTo = '/admin', isAdminMode = false }: LoginFormProps) {
  const router = useRouter()
  const { session, signIn, signOut } = useAuth()
  const [errors, setErrors] = useState<{ email?: string; password?: string }>({})
  const [pending, setPending] = useState(false)
  const [remember, setRemember] = useState(false)
  const [message, setMessage] = useState<string | null>(null)

  useEffect(() => {
    if (session && session.status !== 'guest') {
      if (session.status === 'profile-required') {
        router.replace('/hoan-thien-ho-so')
      } else if (session.user.role === 'ADMIN') {
        // Bất kể login ở form nào, nếu là ADMIN thì luôn tự động chuyển thẳng vào Admin Console
        router.replace(redirectAdminTo)
      } else if (!isAdminMode) {
        // User bình thường ở form login thường -> về trang chủ
        router.replace('/')
      }
    }
  }, [session, router, redirectAdminTo, isAdminMode])

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending) return
    const data = new FormData(event.currentTarget)
    const email = String(data.get('email') ?? '').trim()
    const password = String(data.get('password') ?? '')
    const next: typeof errors = {}
    if (!email) next.email = 'Vui lòng nhập email.'
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 255) next.email = 'Email không hợp lệ.'
    if (!password) next.password = 'Vui lòng nhập mật khẩu.'
    setErrors(next)
    setMessage(null)
    if (Object.keys(next).length) return
    setPending(true)
    try {
      const res = await signIn(email, password, remember)
      // Kiểm tra quyền: nếu ở form admin mà role không phải ADMIN
      if (isAdminMode && res.status === 'authenticated' && res.user.role !== 'ADMIN') {
        await signOut() // Xóa ngay session của user thường khỏi client
        setMessage('Tài khoản này không có quyền Quản trị viên (ADMIN).')
        return
      }

      // Xử lý chuyển hướng ngay sau khi đăng nhập thành công
      if (res.status === 'authenticated') {
        if (res.user.role === 'ADMIN') {
          router.replace(redirectAdminTo)
        } else if (!isAdminMode) {
          router.replace('/')
        }
      } else if (res.status === 'profile-required') {
        router.replace('/hoan-thien-ho-so')
      }
    } catch (error) {
      setMessage(errorMessage(error))
    } finally {
      setPending(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate aria-busy={pending} className="flex flex-col gap-5">
      <FormField id="login-email" name="email" type="email" label="Email"
        placeholder="ban@example.com" autoComplete="email" maxLength={255}
        required disabled={pending} error={errors.email} />
      <FormField id="login-password" name="password" type="password" label="Mật khẩu"
        placeholder="Nhập mật khẩu" autoComplete="current-password"
        required disabled={pending} error={errors.password} />

      <div className="flex items-center gap-2">
        <Checkbox id="remember" checked={remember} onCheckedChange={(value) => setRemember(Boolean(value))} disabled={pending} />
        <Label htmlFor="remember" className="font-normal">Ghi nhớ đăng nhập trên thiết bị này</Label>
      </div>

      {message && <p role="alert" className="rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">{message}</p>}

      <Button type="submit" disabled={pending} className="h-11 text-base">
        {pending ? 'Đang đăng nhập…' : (isAdminMode ? 'Đăng nhập Quản trị' : 'Đăng nhập')}
      </Button>

      <div className="flex flex-col items-center gap-2 text-center text-sm text-muted-foreground">
        {!isAdminMode ? (
          <>
            <p>
              Chưa có tài khoản?{' '}
              <Link href="/dang-ky" className="font-semibold text-primary hover:underline">Đăng ký ngay</Link>
            </p>
            <p className="border-t border-border/80 pt-2 w-full text-xs">
              Bạn là quản trị viên?{' '}
              <Link href="/admin-login" className="font-medium text-primary hover:underline">
                Login as admin
              </Link>
            </p>
          </>
        ) : (
          <p className="border-t border-border/80 pt-2 w-full text-xs">
            Quay lại trang người dùng?{' '}
            <Link href="/dang-nhap" className="font-medium text-primary hover:underline">
              Đăng nhập khách hàng
            </Link>
          </p>
        )}
      </div>
    </form>
  )
}
