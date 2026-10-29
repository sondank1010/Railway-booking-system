'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { ArrowLeft, ArrowRight, Bus, Loader2, Printer, Train } from 'lucide-react'
import { useAuth } from '@/components/auth/auth-provider'
import { Button } from '@/components/ui/button'
import { lookupTickets, ticketDate, ticketPrice, type LookupResult, type TicketInfo } from '@/lib/tickets'

const BOOKING_STATUSES = {
  PENDING: { label: 'Chờ thanh toán', style: 'bg-amber-100 text-amber-800' },
  CONFIRMED: { label: 'Đã xác nhận', style: 'bg-emerald-100 text-emerald-800' },
  EXPIRED: { label: 'Đã hết hạn', style: 'bg-slate-100 text-slate-700' },
  CANCELLED: { label: 'Đã hủy', style: 'bg-red-100 text-red-800' },
}

function VehicleBadge({ ticket }: { ticket: TicketInfo }) {
  return <span className="inline-flex items-center gap-2 rounded-full bg-primary/10 px-3 py-1 text-xs font-semibold text-primary">{ticket.vehicleType === 'BUS' ? <Bus className="size-4" /> : <Train className="size-4" />}{ticket.vehicleType === 'BUS' ? 'BUS · Xe khách' : 'RAIL · Tàu hỏa'}</span>
}

function Detail({ ticket }: { ticket: TicketInfo }) {
  return <article className="overflow-hidden rounded-2xl border bg-card shadow-sm">
    <header className="flex flex-wrap items-center justify-between gap-4 border-b bg-muted/40 p-6 sm:px-8">
      <div><VehicleBadge ticket={ticket} /><h1 className="mt-3 text-xl font-bold">Vé điện tử</h1><p className="mt-1 font-mono text-sm">{ticket.ticketCode}</p></div>
      <div className="text-sm text-muted-foreground">Mã đặt chỗ<p className="mt-1 font-mono font-semibold text-foreground">{ticket.bookingCode}</p></div>
    </header>
    <div className="space-y-8 p-6 sm:p-8">
      <div className="grid gap-5 rounded-xl border border-primary/15 bg-primary/5 p-5 sm:grid-cols-[1fr_auto_1fr]">
        <div><p className="text-xs text-muted-foreground">Điểm đi</p><p className="mt-1 text-xl font-bold">{ticket.originStation}</p><p className="mt-2 text-sm">{ticketDate(ticket.departureAt)}</p></div>
        <div className="flex flex-col items-center justify-center gap-2 text-primary"><span className="text-sm font-semibold">{ticket.tripCode}</span><ArrowRight className="size-5" /></div>
        <div className="sm:text-right"><p className="text-xs text-muted-foreground">Điểm đến</p><p className="mt-1 text-xl font-bold">{ticket.destinationStation}</p><p className="mt-2 text-sm">{ticketDate(ticket.arrivalAt)}</p></div>
      </div>
      <dl className="grid grid-cols-2 gap-6 sm:grid-cols-3">
        {[
          ['Hành khách', ticket.passengerName], ['Phương tiện', ticket.vehicleName],
          [ticket.vehicleType === 'BUS' ? 'Khoang / tầng' : 'Toa tàu', ticket.sectionCode || '—'],
          ['Chỗ ngồi', ticket.seatLabel], ['Loại chỗ', ticket.seatType === 'BED' ? 'Giường nằm' : 'Ghế ngồi'],
          ['Giá vé', ticketPrice(ticket.priceAmount)],
        ].map(([label, value]) => <div key={label}><dt className="text-xs text-muted-foreground">{label}</dt><dd className="mt-2 font-semibold">{value}</dd></div>)}
      </dl>
      {ticket.status !== 'CONFIRMED' && <p className="border-t pt-4 text-sm text-muted-foreground">Trạng thái vé: {({ HELD: 'Đang giữ chỗ', RELEASED: 'Đã giải phóng chỗ' } as Record<string, string>)[ticket.status] ?? ticket.status}</p>}
    </div>
  </article>
}

export function TicketResult({ code, booking }: { code: string; booking: boolean }) {
  const { session, error: sessionError } = useAuth()
  const sessionKey = session ? `${session.status}:${session.user?.id ?? ''}` : ''
  const [state, setState] = useState<{ sessionKey?: string; data?: LookupResult; error?: string }>({})
  useEffect(() => {
    if (!session) return
    const controller = new AbortController()
    async function load() {
      try {
        const contact = session?.status === 'authenticated' ? undefined : sessionStorage.getItem(`ticket-contact:${code}`) ?? undefined
        const data = await lookupTickets(code, contact, controller.signal)
        if (!controller.signal.aborted) setState({ sessionKey, data })
      } catch (error) {
        if (!controller.signal.aborted) setState({ sessionKey, error: error instanceof Error ? error.message : 'Không thể tải vé.' })
      }
    }
    void load()
    return () => controller.abort()
  }, [code, session, sessionKey])

  const data = session && state.sessionKey === sessionKey ? state.data : undefined
  const error = sessionError ?? (state.sessionKey === sessionKey ? state.error : undefined)
  return <main className="mx-auto min-h-[70vh] max-w-5xl space-y-6 px-4 py-10 sm:px-6">
    <nav className="flex flex-wrap items-center justify-between gap-3 print:hidden">
      <Link href="/tra-cuu-ve" className="inline-flex items-center gap-2 text-sm text-primary"><ArrowLeft className="size-4" />Tra cứu vé khác</Link>
      {!booking && data && <Button variant="outline" onClick={() => window.print()}><Printer className="size-4" />In vé / Lưu</Button>}
    </nav>
    {error ? <div role="alert" className="rounded-xl border border-destructive/20 bg-destructive/5 p-6 text-sm">{error}<p className="mt-2">Bạn có thể quay lại tra cứu để nhập lại thông tin.</p></div>
      : !data ? <p role="status" className="flex items-center gap-2 py-16"><Loader2 className="size-5 animate-spin" />Đang tải thông tin vé…</p>
      : booking ? <>
        <header>
          <div className="flex flex-wrap items-center gap-3">
            <p className="text-sm text-muted-foreground">Mã đặt chỗ <span className="font-mono font-semibold text-foreground">{data.bookingCode}</span></p>
            <span className={`inline-flex rounded-full px-3 py-1 text-xs font-semibold ${BOOKING_STATUSES[data.bookingStatus]?.style ?? 'bg-muted text-muted-foreground'}`}>
              Trạng thái đặt chỗ: {BOOKING_STATUSES[data.bookingStatus]?.label ?? 'Chưa có thông tin'}
            </span>
          </div>
          <h1 className="mt-2 text-2xl font-bold">Vé trong đặt chỗ của bạn</h1>
          <p className="mt-2 text-sm text-muted-foreground">{data.tickets.length} vé · Chọn một vé để xem chi tiết</p>
        </header>
        {data.tickets.length === 0 ? <p className="rounded-xl border bg-card p-8 text-muted-foreground">Đặt chỗ này chưa có vé.</p> : <div className="grid gap-4 md:grid-cols-2">{data.tickets.map(ticket => <Link key={ticket.ticketCode} href={`/tra-cuu-ve/ve/${encodeURIComponent(ticket.ticketCode)}`} className="group rounded-xl border bg-card p-6 shadow-sm transition hover:border-primary hover:shadow-md focus-visible:outline-2 focus-visible:outline-primary">
          <div className="flex flex-wrap items-center justify-between gap-2"><VehicleBadge ticket={ticket} /><span className="font-mono text-xs text-muted-foreground">{ticket.ticketCode}</span></div>
          <h2 className="mt-5 text-lg font-semibold">{ticket.originStation} <span className="text-primary">→</span> {ticket.destinationStation}</h2>
          <p className="mt-2 text-sm text-muted-foreground">{ticketDate(ticket.departureAt)} · {ticket.tripCode}</p>
          <p className="mt-4 font-medium">{ticket.passengerName}</p><p className="mt-1 text-sm text-muted-foreground">{ticket.sectionCode ? `${ticket.vehicleType === 'BUS' ? 'Khoang' : 'Toa'} ${ticket.sectionCode} · ` : ''}Chỗ {ticket.seatLabel}</p>
          <div className="mt-5 flex items-center justify-between border-t pt-4"><span className="font-semibold">{ticketPrice(ticket.priceAmount)}</span><span className="inline-flex items-center gap-1 text-sm text-primary">Xem chi tiết<ArrowRight className="size-4" /></span></div>
        </Link>)}</div>}
      </> : data.tickets[0] ? <Detail ticket={data.tickets[0]} /> : <p>Không tìm thấy vé.</p>}
  </main>
}
