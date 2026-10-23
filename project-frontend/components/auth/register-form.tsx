'use client'

import Link from 'next/link'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Label } from '@/components/ui/label'
import { FormField } from './form-field'

interface Errors {
  name?: string
  email?: string
  phone?: string
  password?: string
  confirm?: string
  terms?: string
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const PHONE_PATTERN = /^(0|\+84)\d{9}$/

export function RegisterForm() {
  const [errors, setErrors] = useState<Errors>({})
  const [agreed, setAgreed] = useState(false)
  const [submitted, setSubmitted] = useState(false)

  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const name = String(data.get('name') ?? '').trim()
    const email = String(data.get('email') ?? '').trim()
    const phone = String(data.get('phone') ?? '').replace(/\s/g, '')
    const password = String(data.get('password') ?? '')
    const confirm = String(data.get('confirm') ?? '')

    const next: Errors = {}
    if (!name) next.name = 'Vui lòng nhập họ và tên.'
    if (!email) next.email = 'Vui lòng nhập email.'
    else if (!EMAIL_PATTERN.test(email)) next.email = 'Email không hợp lệ.'
    if (!phone) next.phone = 'Vui lòng nhập số điện thoại.'
    else if (!PHONE_PATTERN.test(phone)) next.phone = 'Số điện thoại không hợp lệ.'
    if (password.length < 8) next.password = 'Mật khẩu cần tối thiểu 8 ký tự.'
    if (confirm !== password) next.confirm = 'Mật khẩu nhập lại không khớp.'
    if (!agreed) next.terms = 'Bạn cần đồng ý với điều khoản để tiếp tục.'

    setErrors(next)
    setSubmitted(Object.keys(next).length === 0)
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-5">
      <FormField
        id="register-name"
        name="name"
        label="Họ và tên"
        placeholder="Nguyễn Văn A"
        autoComplete="name"
        error={errors.name}
      />
      <div className="grid gap-5 sm:grid-cols-2">
        <FormField
          id="register-email"
          name="email"
          type="email"
          label="Email"
          placeholder="ban@example.com"
          autoComplete="email"
          error={errors.email}
        />
        <FormField
          id="register-phone"
          name="phone"
          type="tel"
          label="Số điện thoại"
          placeholder="0901 234 567"
          autoComplete="tel"
          error={errors.phone}
        />
      </div>
      <div className="grid gap-5 sm:grid-cols-2">
        <FormField
          id="register-password"
          name="password"
          type="password"
          label="Mật khẩu"
          placeholder="Tối thiểu 8 ký tự"
          autoComplete="new-password"
          error={errors.password}
        />
        <FormField
          id="register-confirm"
          name="confirm"
          type="password"
          label="Nhập lại mật khẩu"
          placeholder="Nhập lại mật khẩu"
          autoComplete="new-password"
          error={errors.confirm}
        />
      </div>

      <div className="flex flex-col gap-1.5">
        <div className="flex items-start gap-2">
          <Checkbox
            id="terms"
            checked={agreed}
            onCheckedChange={(value) => setAgreed(Boolean(value))}
            aria-invalid={Boolean(errors.terms)}
            className="mt-0.5"
          />
          <Label htmlFor="terms" className="leading-snug font-normal">
            <span>
              Tôi đồng ý với{' '}
              <Link href="#" className="font-medium text-primary hover:underline">
                Điều khoản sử dụng
              </Link>{' '}
              và{' '}
              <Link href="#" className="font-medium text-primary hover:underline">
                Chính sách bảo mật
              </Link>
            </span>
          </Label>
        </div>
        {errors.terms && <p className="text-sm text-destructive">{errors.terms}</p>}
      </div>

      {submitted && (
        <p role="status" className="rounded-lg bg-primary-soft px-3 py-2 text-sm text-foreground">
          Thông tin hợp lệ. Backend xác thực chưa được kết nối nên chưa thể tạo tài khoản.
        </p>
      )}

      <Button type="submit" className="h-11 text-base">
        Tạo tài khoản
      </Button>

      <p className="text-center text-sm text-muted-foreground">
        Đã có tài khoản?{' '}
        <Link href="/dang-nhap" className="font-semibold text-primary hover:underline">
          Đăng nhập
        </Link>
      </p>
    </form>
  )
}
