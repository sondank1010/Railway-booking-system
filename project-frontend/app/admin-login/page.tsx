import type { Metadata } from 'next'
import { CalendarRange, Train, Users } from 'lucide-react'
import { AuthShell } from '@/components/auth/auth-shell'
import { LoginForm } from '@/components/auth/login-form'

export const metadata: Metadata = {
  title: 'Đăng nhập Quản trị viên',
  description: 'Cổng đăng nhập dành cho Quản trị viên RailGo.',
}

const ADMIN_BENEFITS = [
  { icon: CalendarRange, text: 'Quản lý lịch trình, tuyến tàu và giá vé toàn hệ thống' },
  { icon: Train, text: 'Quản lý phương tiện, toa tàu và sơ đồ chỗ ngồi' },
  { icon: Users, text: 'Quản lý người dùng, phân quyền và kiểm soát bảo mật' },
]

export default function AdminLoginPage() {
  return (
    <AuthShell
      title="Đăng nhập Quản trị viên"
      description="Vui lòng đăng nhập với tài khoản có quyền Quản trị viên để tiếp tục."
      asideBadge="Hệ thống Quản trị RailGo"
      asideTitle="Đăng nhập với tư cách admin - quản lí chuyến, phương tiện và người dùng."
      asideBenefits={ADMIN_BENEFITS}
    >
      <LoginForm isAdminMode redirectAdminTo="/admin" />
    </AuthShell>
  )
}
