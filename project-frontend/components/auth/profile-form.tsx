'use client'

import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { useEffect, useState } from 'react'
import { Button } from '@/components/ui/button'
import { errorMessage } from '@/lib/auth/client'
import { useAuth } from './auth-provider'
import { FormField } from './form-field'

export function ProfileForm() {
  const router = useRouter()
  const { session, error, reload, createProfile } = useAuth()
  const [errors, setErrors] = useState<{ firstName?: string; lastName?: string; phone?: string }>({})
  const [pending, setPending] = useState(false)
  const [message, setMessage] = useState<string | null>(null)

  useEffect(() => {
    if (session?.status === 'guest') router.replace('/dang-nhap')
    if (session?.status === 'authenticated') router.replace('/')
  }, [session, router])

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending) return
    const data = new FormData(event.currentTarget)
    const firstName = String(data.get('firstName') ?? '').trim()
    const lastName = String(data.get('lastName') ?? '').trim()
    const phone = String(data.get('phone') ?? '').trim()
    const next: typeof errors = {}
    if (!firstName) next.firstName = 'Vui lòng nhập tên.'
    else if (firstName.length > 150) next.firstName = 'Tên không được quá 150 ký tự.'
    if (!lastName) next.lastName = 'Vui lòng nhập họ và tên đệm.'
    else if (lastName.length > 150) next.lastName = 'Họ và tên đệm không được quá 150 ký tự.'
    if (phone && (phone.length > 30 || !/^[+0-9][0-9 .()-]*$/.test(phone))) {
      next.phone = 'Số điện thoại không hợp lệ (tối đa 30 ký tự).'
    }
    setErrors(next)
    setMessage(null)
    if (Object.keys(next).length) return
    setPending(true)
    try {
      await createProfile({ firstName, lastName, phone: phone || null })
    } catch (error) {
      setMessage(errorMessage(error))
    } finally {
      setPending(false)
    }
  }

  if (error) {
    return <div className="space-y-3"><p role="alert" className="text-sm text-destructive">{error}</p>
      <Button onClick={() => void reload()}>Thử lại</Button></div>
  }
  if (session?.status !== 'profile-required') {
    return <p role="status" className="text-sm text-muted-foreground">Đang kiểm tra tài khoản…</p>
  }

  return (
    <form onSubmit={handleSubmit} noValidate aria-busy={pending} className="flex flex-col gap-5">
      <FormField id="profile-last-name" name="lastName" label="Họ và tên đệm" placeholder="Nguyễn Văn"
        autoComplete="family-name" required maxLength={150} disabled={pending} error={errors.lastName} />
      <FormField id="profile-first-name" name="firstName" label="Tên" placeholder="An"
        autoComplete="given-name" required maxLength={150} disabled={pending} error={errors.firstName} />
      <FormField id="profile-phone" name="phone" type="tel" label="Số điện thoại (không bắt buộc)"
        placeholder="0901 234 567" autoComplete="tel" maxLength={30} disabled={pending} error={errors.phone} />
      {message && <p role="alert" className="rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">{message}</p>}
      <Button type="submit" disabled={pending} className="h-11 text-base">
        {pending ? 'Đang lưu hồ sơ…' : 'Hoàn tất và bắt đầu đặt vé'}
      </Button>
      <Link href="/" className="text-center text-sm font-medium text-primary hover:underline">Về trang chủ</Link>
    </form>
  )
}
