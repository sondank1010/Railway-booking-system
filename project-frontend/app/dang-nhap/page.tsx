import type { Metadata } from 'next'
import { AuthShell } from '@/components/auth/auth-shell'
import { LoginForm } from '@/components/auth/login-form'

export const metadata: Metadata = {
  title: 'Đăng nhập',
  description: 'Đăng nhập tài khoản RailGo để quản lý vé tàu và đặt chỗ nhanh hơn.',
}

export default function LoginPage() {
  return (
    <AuthShell title="Đăng nhập" description="Chào mừng trở lại. Đăng nhập để xem và quản lý vé của bạn.">
      <LoginForm />
    </AuthShell>
  )
}
