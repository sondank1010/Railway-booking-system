'use client'

import { TramFront } from 'lucide-react'
import Link from 'next/link'
import { usePathname } from 'next/navigation'

const FOOTER_LINKS = [
  { label: 'Điều khoản sử dụng', href: '#' },
  { label: 'Chính sách bảo mật', href: '#' },
  { label: 'Quy định đổi trả vé', href: '#' },
  { label: 'Liên hệ', href: '#ho-tro' },
]

export function SiteFooter() {
  const pathname = usePathname()

  if (pathname === '/admin' || (pathname.startsWith('/admin/') && !pathname.startsWith('/admin-login'))) {
    return null
  }

  return (
    <footer className="border-t bg-card text-card-foreground">
      <div className="mx-auto flex w-full max-w-7xl flex-col gap-6 px-4 py-8 sm:px-6 md:flex-row md:items-center md:justify-between">
        <div className="flex items-center gap-2">
          <span className="flex size-7 items-center justify-center rounded-lg bg-primary text-white">
            <TramFront className="size-4" aria-hidden="true" />
          </span>
          <span className="font-bold tracking-tight">RailGo</span>
          <span className="text-sm text-muted-foreground">
            — Hệ thống đặt vé tàu trực tuyến
          </span>
        </div>

        <ul className="flex flex-wrap gap-x-6 gap-y-2 text-sm text-muted-foreground">
          {FOOTER_LINKS.map((link) => (
            <li key={link.label}>
              <Link href={link.href} className="transition-colors hover:text-foreground">
                {link.label}
              </Link>
            </li>
          ))}
        </ul>
      </div>
    </footer>
  )
}
