import { TramFront } from 'lucide-react'
import Link from 'next/link'

const FOOTER_LINKS = [
  { label: 'Điều khoản sử dụng', href: '#' },
  { label: 'Chính sách bảo mật', href: '#' },
  { label: 'Quy định đổi trả vé', href: '#' },
  { label: 'Liên hệ', href: '#ho-tro' },
]

export function SiteFooter() {
  return (
    <footer id="ho-tro" className="border-t bg-card">
      <div className="mx-auto flex w-full max-w-7xl flex-col gap-6 px-4 py-8 sm:px-6 md:flex-row md:items-center md:justify-between">
        <div className="flex items-center gap-2">
          <span className="flex size-7 items-center justify-center rounded-md bg-navy text-navy-foreground">
            <TramFront className="size-4" aria-hidden="true" />
          </span>
          <span className="font-bold">RailGo</span>
          <span className="text-sm text-muted-foreground">Tổng đài hỗ trợ 1900 0000</span>
        </div>
        <nav aria-label="Liên kết chân trang">
          <ul className="flex flex-wrap gap-x-6 gap-y-2 text-sm text-muted-foreground">
            {FOOTER_LINKS.map((link) => (
              <li key={link.label}>
                <Link href={link.href} className="hover:text-foreground hover:underline">
                  {link.label}
                </Link>
              </li>
            ))}
          </ul>
        </nav>
      </div>
    </footer>
  )
}
