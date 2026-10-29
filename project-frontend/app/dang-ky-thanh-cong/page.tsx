import type { Metadata } from 'next'
import { RegistrationConfirmation } from '@/components/auth/registration-confirmation'

export const metadata: Metadata = {
  title: 'Xác nhận đăng ký',
  robots: { index: false, follow: false },
}

export default function RegistrationSuccessPage() {
  return <RegistrationConfirmation />
}
