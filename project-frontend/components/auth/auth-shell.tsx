import { BellRing, CheckCircle2, Ticket } from 'lucide-react'

const DEFAULT_BENEFITS = [
  { icon: Ticket, text: 'Lưu thông tin hành khách, đặt vé chỉ với vài bước' },
  { icon: BellRing, text: 'Nhận thông báo khi tàu thay đổi giờ chạy hoặc sân ga' },
  { icon: CheckCircle2, text: 'Quản lý, đổi và hủy vé tại một nơi' },
]

export interface AuthShellProps {
  title: string
  description: string
  asideBadge?: string
  asideTitle?: string
  asideBenefits?: Array<{ icon: React.ComponentType<{ className?: string }>; text: string }>
  children: React.ReactNode
}

export function AuthShell({
  title,
  description,
  asideBadge = 'Tài khoản RailGo',
  asideTitle = 'Một tài khoản cho mọi chuyến đi',
  asideBenefits = DEFAULT_BENEFITS,
  children,
}: AuthShellProps) {
  return (
    <main className="mx-auto grid w-full max-w-5xl gap-0 px-4 py-8 sm:px-6 sm:py-12 md:grid-cols-[2fr_3fr]">
      <aside className="hidden flex-col justify-between rounded-l-xl bg-navy p-8 text-navy-foreground md:flex">
        <div>
          <p className="text-sm font-semibold text-white/60">{asideBadge}</p>
          <p className="mt-2 text-2xl leading-snug font-bold text-balance">
            {asideTitle}
          </p>
        </div>
        <ul className="flex flex-col gap-4">
          {asideBenefits.map((benefit) => (
            <li key={benefit.text} className="flex items-start gap-3 text-sm leading-relaxed text-white/85">
              <benefit.icon className="mt-0.5 size-5 shrink-0 text-white" aria-hidden="true" />
              {benefit.text}
            </li>
          ))}
        </ul>
      </aside>

      <section
        aria-labelledby="auth-title"
        className="rounded-xl border bg-card p-6 sm:p-8 md:rounded-l-none md:border-l-0"
      >
        <h1 id="auth-title" className="text-2xl font-bold tracking-tight">
          {title}
        </h1>
        <p className="mt-1 mb-6 text-sm text-muted-foreground">{description}</p>
        {children}
      </section>
    </main>
  )
}
