'use client'

import { CheckCircle2, CircleAlert, MailCheck } from 'lucide-react'
import Link from 'next/link'
import { useEffect, useState } from 'react'
import { buttonVariants } from '@/components/ui/button'
import { AuthShell } from './auth-shell'

type Result = 'loading' | 'success' | 'error' | 'unknown'

export function RegistrationConfirmation() {
  const [result, setResult] = useState<Result>('loading')

  useEffect(() => {
    // Read the provider's fragment after hydration; never persist its tokens.
    const timer = window.setTimeout(() => {
      const url = new URL(window.location.href)
      const fragment = new URLSearchParams(url.hash.slice(1))
      const failed = fragment.has('error') || fragment.has('error_code')
        || url.searchParams.has('error') || url.searchParams.has('error_code')
      const confirmed = Boolean(fragment.get('access_token'))
        && ['signup', 'email'].includes(fragment.get('type') ?? 'signup')
      setResult(failed ? 'error' : confirmed ? 'success' : 'unknown')
      // Remove provider tokens and error parameters from the address bar.
      window.history.replaceState(window.history.state, '', url.pathname)
    }, 0)
    return () => window.clearTimeout(timer)
  }, [])

  const success = result === 'success'
  const failed = result === 'error'
  const title = result === 'loading' ? 'Đang kiểm tra xác nhận…'
    : success ? 'Đăng ký thành công!'
      : failed ? 'Liên kết xác nhận không hợp lệ' : 'Xác nhận đăng ký'
  const description = success ? 'Email của bạn đã được xác nhận. Chào mừng bạn đến với RailGo.'
    : failed ? 'Liên kết có thể đã hết hạn hoặc đã được sử dụng.'
      : 'Hoàn tất xác nhận email để bắt đầu hành trình cùng RailGo.'
  const Icon = success ? CheckCircle2 : failed ? CircleAlert : MailCheck

  return (
    <AuthShell title={title} description={description}>
      <div role="status" aria-live="polite" className="flex flex-col items-center gap-5 py-4 text-center">
        <div className={`flex size-20 items-center justify-center rounded-full ${failed ? 'bg-destructive/10 text-destructive' : 'bg-primary-soft text-primary'}`}>
          <Icon className="size-10" aria-hidden="true" />
        </div>
        <p className="max-w-sm text-sm leading-relaxed text-muted-foreground">
          {success ? 'Hãy đăng nhập và bổ sung họ tên để hoàn thiện hồ sơ. Sau đó bạn có thể đặt vé và quản lý chuyến đi.'
            : failed ? 'Bạn có thể thử đăng nhập nếu đã xác nhận email trước đó, hoặc đăng ký lại để nhận hướng dẫn xác nhận.'
              : result === 'loading' ? 'Vui lòng đợi trong giây lát.'
                : 'Nếu bạn đã bấm liên kết xác nhận trong email, hãy đăng nhập để tiếp tục. Nếu chưa, vui lòng kiểm tra hộp thư và thư rác.'}
        </p>
        {result !== 'loading' && (
          <>
            <Link href="/dang-nhap" className={buttonVariants({ className: 'h-11 w-full' })}>Đăng nhập để tiếp tục</Link>
            <Link href={failed ? '/dang-ky' : '/'} className="text-sm font-medium text-primary hover:underline">
              {failed ? 'Quay lại đăng ký' : 'Về trang chủ'}
            </Link>
          </>
        )}
      </div>
    </AuthShell>
  )
}
