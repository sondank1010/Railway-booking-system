'use client'

import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { useEffect, useState } from 'react'
import { Button, buttonVariants } from '@/components/ui/button'
import { AuthError, authRequest, errorMessage } from '@/lib/auth/client'
import { useAuth } from './auth-provider'
import { FormField } from './form-field'

export function RegisterForm() {
  const router = useRouter()
  const { session } = useAuth()
  const [errors, setErrors] = useState<{ email?: string; password?: string; confirm?: string }>({})
  const [pending, setPending] = useState(false)
  const [submittedEmail, setSubmittedEmail] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)

  useEffect(() => {
    if (session && session.status !== 'guest') {
      router.replace(session.status === 'profile-required' ? '/hoan-thien-ho-so' : '/')
    }
  }, [session, router])

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending) return
    const data = new FormData(event.currentTarget)
    const email = String(data.get('email') ?? '').trim()
    const password = String(data.get('password') ?? '')
    const confirm = String(data.get('confirm') ?? '')
    const next: typeof errors = {}
    if (!email) next.email = 'Vui lòng nhập email.'
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 255) next.email = 'Email không hợp lệ.'
    if (password.length < 8 || password.length > 128) next.password = 'Mật khẩu cần từ 8 đến 128 ký tự.'
    if (confirm !== password) next.confirm = 'Mật khẩu nhập lại không khớp.'
    setErrors(next)
    setMessage(null)
    if (Object.keys(next).length) return
    setPending(true)
    try {
      await authRequest('register', { email, password })
      setSubmittedEmail(email)
    } catch (error) {
      if (error instanceof AuthError && error.code === 'ACCOUNT_ALREADY_EXISTS') {
        setErrors({ email: error.message })
      } else {
        setMessage(errorMessage(error))
      }
    } finally {
      setPending(false)
    }
  }

  if (submittedEmail) {
    return (
      <div className="space-y-5">
        <div role="status" className="space-y-2 rounded-lg bg-primary-soft p-4 text-sm">
          <p className="font-semibold">Kiểm tra email để tiếp tục đăng ký</p>
          <p>Vui lòng kiểm tra hộp thư <strong className="break-all">{submittedEmail}</strong> và thư rác để xác nhận email.</p>
          <p>Sau khi xác nhận, hãy đăng nhập để bổ sung thông tin cá nhân.</p>
        </div>
        <Link href="/dang-nhap" className={buttonVariants({ className: 'h-11 w-full' })}>Đến trang đăng nhập</Link>
        <button type="button" className="text-sm font-medium text-primary hover:underline"
          onClick={() => setSubmittedEmail(null)}>Nhập lại email đăng ký</button>
      </div>
    )
  }

  return (
    <form onSubmit={handleSubmit} noValidate aria-busy={pending} className="flex flex-col gap-5">
      <FormField id="register-email" name="email" type="email" label="Email"
        placeholder="ban@example.com" autoComplete="email" required maxLength={255}
        disabled={pending} error={errors.email} />
      <FormField id="register-password" name="password" type="password" label="Mật khẩu"
        placeholder="Từ 8 đến 128 ký tự" autoComplete="new-password" required minLength={8} maxLength={128}
        disabled={pending} error={errors.password} />
      <FormField id="register-confirm" name="confirm" type="password" label="Nhập lại mật khẩu"
        placeholder="Nhập lại mật khẩu" autoComplete="new-password" required maxLength={128}
        disabled={pending} error={errors.confirm} />

      <p className="text-sm text-muted-foreground">Bạn sẽ bổ sung họ tên và số điện thoại sau khi xác nhận email và đăng nhập.</p>
      {message && <p role="alert" className="rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">{message}</p>}
      <Button type="submit" disabled={pending} className="h-11 text-base">
        {pending ? 'Đang gửi đăng ký…' : 'Đăng ký'}
      </Button>
      <p className="text-center text-sm text-muted-foreground">
        Đã có tài khoản?{' '}
        <Link href="/dang-nhap" className="font-semibold text-primary hover:underline">Đăng nhập</Link>
      </p>
    </form>
  )
}
