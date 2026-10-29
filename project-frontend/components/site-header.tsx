'use client'

import { Menu, ShoppingCart, TramFront, X } from 'lucide-react'
import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { useState } from 'react'
import { AccountMenu } from '@/components/auth/account-menu'
import { cn } from '@/lib/utils'

const NAV_ITEMS = [
  { label: 'Đặt vé', href: '/' },
  { label: 'Lịch trình', href: '#lich-trinh' },
  { label: 'Tra cứu vé', href: '/tra-cuu-ve' },
  { label: 'Đơn hàng và vé của tôi', href: '#ve-cua-toi' },
]

export function SiteHeader() {
  const pathname = usePathname()
  const [open, setOpen] = useState(false)

  if (pathname === '/admin' || (pathname.startsWith('/admin/') && !pathname.startsWith('/admin-login'))) {
    return null
  }

  return (
    <header className="sticky top-0 z-50 bg-navy text-navy-foreground">
      <div className="mx-auto flex h-16 w-full max-w-7xl items-center gap-6 px-4 sm:px-6">
        <Link href="/" className="flex items-center gap-2" aria-label="RailGo - Trang chủ">
          <span className="flex size-8 items-center justify-center rounded-lg bg-primary">
            <TramFront className="size-5" aria-hidden="true" />
          </span>
          <span className="text-lg font-bold tracking-tight">RailGo</span>
        </Link>

        <nav aria-label="Điều hướng chính" className="hidden flex-1 md:block">
          <ul className="flex items-center gap-1">
            {NAV_ITEMS.map((item) => {
              const active =
                item.href === '/'
                  ? pathname === '/'
                  : pathname === item.href || (item.href !== '#' && pathname.startsWith(`${item.href}/`))
              return (
                <li key={item.label}>
                  <Link
                    href={item.href}
                    aria-current={active ? 'page' : undefined}
                    className={cn(
                      'relative inline-flex h-16 items-center px-3 text-sm font-medium text-white/75 transition-colors hover:text-white',
                      active &&
                        'text-white after:absolute after:inset-x-3 after:bottom-0 after:h-0.5 after:bg-white',
                    )}
                  >
                    {item.label}
                  </Link>
                </li>
              )
            })}
          </ul>
        </nav>

        <div className="ml-auto hidden items-center gap-3 md:flex">
          <Link
            href="/gio-hang"
            className="relative inline-flex h-9 items-center gap-2 rounded-lg px-2.5 text-sm font-medium text-white/80 transition-colors hover:bg-white/10 hover:text-white"
            title="Giỏ hàng - Booking chưa thanh toán"
          >
            <div className="relative flex items-center">
              <ShoppingCart className="size-4.5" aria-hidden="true" />
              <span className="absolute -top-1.5 -right-2 flex size-4 items-center justify-center rounded-full bg-destructive text-[10px] font-bold text-destructive-foreground">
                0
              </span>
            </div>
            <span>Giỏ hàng</span>
          </Link>
          <AccountMenu />
        </div>

        <button
          type="button"
          className="ml-auto inline-flex size-10 items-center justify-center rounded-lg hover:bg-white/10 md:hidden"
          aria-expanded={open}
          aria-controls="mobile-menu"
          aria-label={open ? 'Đóng menu' : 'Mở menu'}
          onClick={() => setOpen((value) => !value)}
        >
          {open ? <X className="size-5" /> : <Menu className="size-5" />}
        </button>
      </div>

      {open && (
        <div id="mobile-menu" className="border-t border-white/10 px-4 pb-4 md:hidden">
          <ul className="flex flex-col py-2">
            {NAV_ITEMS.map((item) => (
              <li key={item.label}>
                <Link
                  href={item.href}
                  onClick={() => setOpen(false)}
                  className="flex h-11 items-center text-sm font-medium text-white/85"
                >
                  {item.label}
                </Link>
              </li>
            ))}
          </ul>
          <div className="border-t border-white/10 pt-2 pb-1">
            <Link
              href="/gio-hang"
              onClick={() => setOpen(false)}
              className="flex h-11 items-center justify-between text-sm font-medium text-white/85"
            >
              <span className="flex items-center gap-2">
                <ShoppingCart className="size-4.5" />
                Giỏ hàng (Chờ thanh toán)
              </span>
              <span className="flex size-5 items-center justify-center rounded-full bg-destructive text-[11px] font-bold text-destructive-foreground">
                0
              </span>
            </Link>
          </div>
          <div className="flex flex-wrap gap-2 pt-2">
            <AccountMenu onNavigate={() => setOpen(false)} />
          </div>
        </div>
      )}
    </header>
  )
}

