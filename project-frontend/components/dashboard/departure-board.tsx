'use client'

import { useEffect, useRef, useState } from 'react'
import { BusFront, TrainFront, Pause, Play, RefreshCw } from 'lucide-react'
import type { DepartureData, Trip, TripStatus } from '@/lib/departures'

const STATUS: Record<TripStatus, string> = {
  SCHEDULED: 'Đã lên lịch', BOARDING: 'Đang đón khách', DEPARTED: 'Đã khởi hành',
  ARRIVED: 'Đã đến', CANCELLED: 'Đã hủy',
}
const STATUS_STYLES: Record<TripStatus, string> = {
  SCHEDULED: 'border-blue-200 bg-blue-100 text-blue-800',
  BOARDING: 'border-amber-300 bg-amber-100 text-amber-900',
  DEPARTED: 'border-violet-200 bg-violet-100 text-violet-800',
  ARRIVED: 'border-emerald-200 bg-emerald-100 text-emerald-800',
  CANCELLED: 'border-red-200 bg-red-100 text-red-800',
}
const time = (value: string) => new Intl.DateTimeFormat('vi-VN', {
  timeZone: 'Asia/Ho_Chi_Minh', hour: '2-digit', minute: '2-digit',
}).format(new Date(value))
const tripDate = (value: string) => new Intl.DateTimeFormat('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', day: '2-digit', month: '2-digit', year: 'numeric' }).format(new Date(value))

function Board({ type, trips, routes }: { type: 'RAILWAY' | 'BUS'; trips: Trip[]; routes: DepartureData['routes'] }) {
  const viewport = useRef<HTMLDivElement>(null)
  const list = useRef<HTMLDivElement>(null)
  const [overflow, setOverflow] = useState(false)
  const [paused, setPaused] = useState(false)
  const interacting = useRef(false)
  const railway = type === 'RAILWAY'
  const Icon = railway ? TrainFront : BusFront
  useEffect(() => {
    const node = viewport.current
    const content = list.current
    if (!node || !content) return
    const observer = new ResizeObserver(() => setOverflow(content.offsetHeight > node.clientHeight))
    observer.observe(node)
    observer.observe(content)
    return () => observer.disconnect()
  }, [trips.length])
  useEffect(() => {
    const node = viewport.current
    const content = list.current
    if (!node || !content || !overflow || paused) return
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)')
    let frame = 0
    let previous = 0
    let position = node.scrollTop
    const tick = (now: number) => {
      if (previous && !interacting.current && !motion.matches && !document.hidden) {
        position += Math.min(now - previous, 50) * 0.018
        if (position >= content.offsetHeight) position -= content.offsetHeight
        node.scrollTop = position
      } else position = node.scrollTop
      previous = now
      frame = requestAnimationFrame(tick)
    }
    frame = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(frame)
  }, [overflow, paused, trips.length])
  const cards = () => trips.map(trip => (
    <article key={trip.id} data-trip-id={trip.id} className="grid grid-cols-[5rem_minmax(0,1fr)] items-center gap-x-4 gap-y-2 rounded-xl border bg-background p-4 transition-colors hover:border-primary/40 hover:bg-primary/5 sm:grid-cols-[5rem_minmax(0,1fr)_auto]">
      <div><p className="text-xl font-bold text-primary tabular-nums">{time(trip.departureAt)}</p><p className="text-xs text-muted-foreground">{tripDate(trip.departureAt)}</p></div>
      <div className="min-w-0"><p className="font-semibold break-words">{routes.find(route => route.id === trip.routeId)?.name}</p><p className="mt-1 text-sm text-muted-foreground"><span className="font-semibold text-foreground/80">{trip.tripCode}</span> · Đến {time(trip.arrivalAt)} <span className="text-xs">{new Intl.DateTimeFormat('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', day: '2-digit', month: '2-digit' }).format(new Date(trip.arrivalAt))}</span></p></div>
      <span className={`col-start-2 inline-flex w-fit items-center gap-1.5 whitespace-nowrap rounded-full border px-2.5 py-1 text-xs font-semibold sm:col-start-auto ${STATUS_STYLES[trip.status] ?? 'border-border bg-muted text-muted-foreground'}`}>
        <span aria-hidden="true" className="size-1.5 shrink-0 rounded-full bg-current" />
        {STATUS[trip.status] ?? trip.status}
      </span>
    </article>
  ))
  return (
    <section aria-labelledby={`board-${type}`} className="min-w-0 overflow-hidden rounded-2xl border bg-card shadow-sm">
      <div className="flex items-center gap-3 border-b p-5">
        <span className="rounded-xl bg-primary/10 p-3 text-primary"><Icon size={22} /></span>
        <div className="flex-1"><h2 id={`board-${type}`} className="text-lg font-bold">Bảng giờ {railway ? 'tàu' : 'bus'}</h2><p className="text-sm text-muted-foreground">{trips.length} chuyến đã tải</p></div>
        {overflow && <button type="button" onClick={() => setPaused(!paused)} aria-label={paused ? 'Tiếp tục tự cuộn' : 'Dừng tự cuộn'} aria-pressed={paused} className="rounded-lg border p-2 hover:bg-muted">{paused ? <Play size={16} /> : <Pause size={16} />}</button>}
      </div>
      <div ref={viewport} tabIndex={0} aria-label={`Danh sách chuyến ${railway ? 'tàu' : 'bus'}`} onMouseEnter={() => { interacting.current = true }} onMouseLeave={() => { interacting.current = false }} onFocus={() => { interacting.current = true }} onBlur={() => { interacting.current = false }} onTouchStart={() => { interacting.current = true }} className="h-[440px] overflow-y-auto p-3 sm:h-[500px]">
        {trips.length === 0 ? <p className="py-16 text-center text-sm text-muted-foreground">Chưa có chuyến {railway ? 'tàu' : 'bus'} phù hợp với bộ lọc hiện tại.</p> : <><div ref={list} className="space-y-3 pb-3">{cards()}</div>{overflow && <div aria-hidden="true" className="space-y-3 pb-3">{cards()}</div>}</>}
      </div>
    </section>
  )
}

export function DepartureBoard() {
  const [date, setDate] = useState('')
  const [choosingDate, setChoosingDate] = useState(false)
  const [data, setData] = useState<DepartureData>({ trips: [], routes: [], last: true })
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    async function load() {
      setLoading(true)
      setError('')
      try {
        const response = await fetch(`/api/departures?date=${date}&page=${page}`, { signal: controller.signal, cache: 'no-store' })
        const result = await response.json()
        if (!response.ok) throw new Error(result.message)
        if (!controller.signal.aborted) setData(previous => ({ ...result, trips: page === 0 ? result.trips : Array.from(new Map([...previous.trips, ...result.trips].map((trip: Trip) => [trip.id, trip])).values()) }))
      } catch (error) {
        if (!controller.signal.aborted) setError(error instanceof Error ? error.message : 'Không tải được lịch chuyến.')
      } finally { if (!controller.signal.aborted) setLoading(false) }
    }
    void load()
    return () => controller.abort()
  }, [date, page, retry])
  return (
    <section id="lich-trinh" className="scroll-mt-20 space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div><h2 className="text-xl font-bold">Bảng giờ tàu / bus</h2><p className="text-sm text-muted-foreground">{date ? 'Lịch khởi hành theo ngày' : 'Toàn thời gian'} · Giờ Việt Nam</p></div>
        <div className="flex flex-wrap items-center gap-2">
          <button type="button" aria-expanded={choosingDate} aria-controls="departure-date-filter" onClick={() => setChoosingDate(value => !value)} className="rounded-lg border bg-card px-3 py-2 text-sm font-medium">
            {date ? tripDate(`${date}T00:00:00+07:00`) : 'Toàn thời gian'} <span aria-hidden="true">▾</span>
          </button>
          {choosingDate && <div id="departure-date-filter" className="flex flex-wrap items-center gap-2">
            <label className="flex items-center gap-2 text-sm">Chọn ngày
              <input type="date" value={date} onChange={event => { setDate(event.target.value); setPage(0); setData({ trips: [], routes: [], last: true }) }} className="rounded-lg border bg-card px-3 py-2" />
            </label>
            <button type="button" onClick={() => { setDate(''); setPage(0); setData({ trips: [], routes: [], last: true }); setChoosingDate(false) }} className="rounded-lg border px-3 py-2 text-sm">Toàn thời gian</button>
          </div>}
        </div>
      </div>
      {loading && <p role="status" className="text-sm text-muted-foreground">Đang tải lịch chuyến…</p>}
      {error && <div role="alert" className="flex items-center gap-3 rounded-xl border p-4 text-sm">{error}<button type="button" onClick={() => setRetry(value => value + 1)} className="flex items-center gap-2 font-semibold text-primary"><RefreshCw size={16} />Thử lại</button></div>}
      <div className="grid gap-5 xl:grid-cols-2">{(['RAILWAY', 'BUS'] as const).map(type => <Board key={`${type}-${date}`} type={type} routes={data.routes} trips={data.trips.filter(trip => data.routes.some(route => route.id === trip.routeId && route.transportType === type))} />)}</div>
      {!data.last && <button type="button" disabled={loading || !!error} onClick={() => setPage(value => value + 1)} className="rounded-lg border bg-card px-4 py-2 text-sm font-medium disabled:opacity-50">{loading ? 'Đang tải…' : 'Tải thêm chuyến'}</button>}
    </section>
  )
}

