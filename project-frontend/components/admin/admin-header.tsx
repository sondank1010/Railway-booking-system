'use client'
import { useState } from 'react'
import Link from 'next/link'
import { usePathname, useRouter } from 'next/navigation'
import {
  ArrowUpRight,
  ChevronDown,
  LogOut,
  Menu,
  TramFront,
  X,
} from 'lucide-react'
import { useAuth } from '@/components/auth/auth-provider'

const nav = [
  { label: 'Tổng quan', href: '/admin' },
  { label: 'Phương tiện', href: '/admin/vehicles' },
  { label: 'Chuyến đi', href: '/admin/trips' },
  { label: 'Tuyến', href: '/admin/routes' },
  { label: 'Ga / bến', href: '/admin/stations' },
]
export function AdminHeader() {
  const pathname = usePathname()
  const router = useRouter()
  const { session, signOut } = useAuth()
  const [mobile, setMobile] = useState(false)
  const [account, setAccount] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const name =
    session?.status === 'authenticated'
      ? `${session.user.lastName} ${session.user.firstName}`
      : 'Quản trị viên'
  async function logout() {
    setBusy(true)
    setError('')
    try {
      await signOut()
      router.replace('/admin-login')
    } catch {
      setError('Đăng xuất chưa hoàn tất. Vui lòng thử lại.')
    } finally {
      setBusy(false)
    }
  }
  return (
    <header className="admin-header">
      <div className="admin-header-inner">
        <Link href="/admin" className="admin-brand">
          <span className="admin-brand-icon">
            <TramFront size={22} />
          </span>
          <span>
            rail<span className="admin-brand-blue">go</span>
            <small>CONSOLE</small>
          </span>
        </Link>
        <span className="admin-header-divider" />
        <nav className="admin-desktop-nav" aria-label="Điều hướng quản trị">
          {nav.map((item) => {
            const active =
              item.href === '/admin'
                ? pathname === item.href
                : pathname.startsWith(item.href)
            return (
              <Link
                key={item.href}
                href={item.href}
                aria-current={active ? 'page' : undefined}
                className={active ? 'is-active' : ''}
              >
                {item.label}
              </Link>
            )
          })}
        </nav>
        <div className="admin-account">
          <button
            className="admin-account-button"
            aria-expanded={account}
            onClick={() => setAccount(!account)}
          >
            <span className="admin-avatar">{name.trim().charAt(0)}</span>
            <span className="admin-account-name">
              {name}
              <small>Quản trị viên</small>
            </span>
            <ChevronDown size={14} />
          </button>
          {account && (
            <>
              <button
                className="admin-dismiss"
                aria-label="Đóng menu tài khoản"
                onClick={() => setAccount(false)}
              />
              <div className="admin-account-menu">
                <Link href="/" onClick={() => setAccount(false)}>
                  Trang đặt vé <ArrowUpRight size={15} />
                </Link>
                <button onClick={logout} disabled={busy}>
                  <LogOut size={15} />
                  {busy ? 'Đang đăng xuất…' : 'Đăng xuất'}
                </button>
                {error && <p role="alert">{error}</p>}
              </div>
            </>
          )}
        </div>
        <button
          className="admin-mobile-toggle admin-icon-btn"
          aria-label="Menu điều hướng"
          aria-expanded={mobile}
          onClick={() => setMobile(!mobile)}
        >
          {mobile ? <X size={22} /> : <Menu size={22} />}
        </button>
      </div>
      {mobile && (
        <nav className="admin-mobile-nav" aria-label="Điều hướng mobile">
          {nav.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              onClick={() => setMobile(false)}
              aria-current={
                pathname === item.href ||
                (item.href !== '/admin' && pathname.startsWith(item.href))
                  ? 'page'
                  : undefined
              }
            >
              {item.label}
            </Link>
          ))}
        </nav>
      )}
    </header>
  )
}
