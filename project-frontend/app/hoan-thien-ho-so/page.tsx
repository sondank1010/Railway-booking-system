import type { Metadata } from 'next'
import { AuthShell } from '@/components/auth/auth-shell'
import { ProfileForm } from '@/components/auth/profile-form'

export const metadata: Metadata = { title: 'Hoàn thiện hồ sơ' }

export default function CompleteProfilePage() {
  return (
    <AuthShell title="Hoàn thiện hồ sơ" description="Bổ sung thông tin cá nhân để bắt đầu đặt vé và quản lý chuyến đi.">
      <ProfileForm />
    </AuthShell>
  )
}
