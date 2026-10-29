import type { Metadata, Viewport } from 'next'
import { Suspense } from 'react'
import { Be_Vietnam_Pro } from 'next/font/google'
import { SiteFooter } from '@/components/site-footer'
import { SiteHeader } from '@/components/site-header'
import { AuthProvider } from '@/components/auth/auth-provider'
import './globals.css'

const beVietnamPro = Be_Vietnam_Pro({
  subsets: ['vietnamese', 'latin'],
  weight: ['400', '500', '600', '700'],
  variable: '--font-be-vietnam-pro',
  display: 'swap',
})

export const metadata: Metadata = {
  title: {
    default: 'RailGo - Đặt vé tàu hỏa trực tuyến',
    template: '%s | RailGo',
  },
  description:
    'Tìm chuyến, đặt vé tàu hỏa nhanh chóng các tuyến trên cả nước.',
}

export const viewport: Viewport = {
  colorScheme: 'light',
  themeColor: '#0b2545',
}

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode
}>) {
  return (
    <html lang="vi" className={beVietnamPro.variable}>
      <body className="flex min-h-screen flex-col antialiased">
        <AuthProvider>
          <Suspense fallback={<div className="h-16 bg-navy" />}>
            <SiteHeader />
          </Suspense>
          <div className="flex-1">{children}</div>
          <Suspense fallback={null}>
            <SiteFooter />
          </Suspense>
        </AuthProvider>
      </body>
    </html>
  )
}
