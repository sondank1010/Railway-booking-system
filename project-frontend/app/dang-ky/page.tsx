import type { Metadata } from 'next'
import { AuthShell } from '@/components/auth/auth-shell'
import { RegisterForm } from '@/components/auth/register-form'

export const metadata: Metadata = {
  title: 'Đăng ký',
  description: 'Tạo tài khoản RailGo để đặt vé tàu và nhận thông báo chuyến đi.',
}

export default function RegisterPage() {
  return (
    <AuthShell title="Tạo tài khoản" description="Chỉ mất một phút để bắt đầu đặt vé tàu trực tuyến.">
      <RegisterForm />
    </AuthShell>
  )
}
