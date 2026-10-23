'use client'

import Link from 'next/link'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Label } from '@/components/ui/label'
import { FormField } from './form-field'

interface Errors {
  email?: string
  password?: string
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export function LoginForm() {
  const [errors, setErrors] = useState<Errors>({})
  const [submitted, setSubmitted] = useState(false)

  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const email = String(data.get('email') ?? '').trim()
    const password = String(data.get('password') ?? '')

    const next: Errors = {}
    if (!email) next.email = 'Vui lòng nhập email.'
    else if (!EMAIL_PATTERN.test(email)) next.email = 'Email không hợp lệ.'
    if (!password) next.password = 'Vui lòng nhập mật khẩu.'

    setErrors(next)
    setSubmitted(Object.keys(next).length === 0)
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-5">
      <FormField
        id="login-email"
        name="email"
        type="email"
        label="Email"
        placeholder="ban@example.com"
        autoComplete="email"
        error={errors.email}
      />
      <FormField
        id="login-password"
        name="password"
        type="password"
        label="Mật khẩu"
        placeholder="Nhập mật khẩu"
        autoComplete="current-password"
        error={errors.password}
        labelAside={
          <Link href="#" className="text-sm font-medium text-primary hover:underline">
            Quên mật khẩu?
          </Link>
        }
      />

      <div className="flex items-center gap-2">
        <Checkbox id="remember" name="remember" />
        <Label htmlFor="remember" className="font-normal">
          Ghi nhớ đăng nhập
        </Label>
      </div>

      {submitted && (
        <p role="status" className="rounded-lg bg-primary-soft px-3 py-2 text-sm text-foreground">
          Thông tin hợp lệ. Backend xác thực chưa được kết nối nên chưa thể đăng nhập.
        </p>
      )}

      <Button type="submit" className="h-11 text-base">
        Đăng nhập
      </Button>

      <p className="text-center text-sm text-muted-foreground">
        Chưa có tài khoản?{' '}
        <Link href="/dang-ky" className="font-semibold text-primary hover:underline">
          Đăng ký ngay
        </Link>
      </p>
    </form>
  )
}
