'use client'

import { ArrowLeftRight, CalendarDays, MapPin, Search } from 'lucide-react'
import { useId, useState, useSyncExternalStore } from 'react'
import { Button } from '@/components/ui/button'
import { RECENT_SEARCHES, SEAT_CLASSES, STATIONS } from '@/lib/sample-data'
import { cn } from '@/lib/utils'

type TripType = 'one-way' | 'round-trip'

function subscribeToDateChange(onChange: () => void) {
  const interval = window.setInterval(onChange, 60_000)
  window.addEventListener('focus', onChange)
  return () => {
    window.clearInterval(interval)
    window.removeEventListener('focus', onChange)
  }
}

function getLocalDate() {
  const now = new Date()
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function getServerDate() {
  return undefined
}

const TRIP_TYPES: { value: TripType; label: string }[] = [
  { value: 'one-way', label: 'Một chiều' },
  { value: 'round-trip', label: 'Khứ hồi' },
]

const selectClassName =
  'h-9 rounded-lg border border-white/25 bg-transparent px-2.5 text-sm font-medium text-white outline-none focus-visible:ring-2 focus-visible:ring-white/60 [&>option]:text-foreground'

function Field({
  label,
  icon: Icon,
  children,
  className,
}: {
  label: string
  icon: React.ComponentType<{ className?: string }>
  children: React.ReactNode
  className?: string
}) {
  return (
    <label
      className={cn(
        'flex min-w-0 flex-1 cursor-text items-center gap-3 px-4 py-2.5 focus-within:bg-primary-soft',
        className,
      )}
    >
      <Icon className="size-5 shrink-0 text-muted-foreground" aria-hidden="true" />
      <span className="flex min-w-0 flex-1 flex-col">
        <span className="text-xs font-medium text-muted-foreground">{label}</span>
        {children}
      </span>
    </label>
  )
}

const inputClassName =
  'h-7 w-full min-w-0 bg-transparent text-base font-semibold text-foreground outline-none placeholder:font-normal placeholder:text-muted-foreground disabled:cursor-not-allowed disabled:text-muted-foreground'

export function SearchPanel() {
  const listId = useId()
  const [tripType, setTripType] = useState<TripType>('one-way')
  const [from, setFrom] = useState('Hà Nội')
  const [to, setTo] = useState('')
  const [departDate, setDepartDate] = useState('')
  const [returnDate, setReturnDate] = useState('')
  const [passengers, setPassengers] = useState('1')
  const [seatClass, setSeatClass] = useState(SEAT_CLASSES[0])
  const today = useSyncExternalStore(subscribeToDateChange, getLocalDate, getServerDate)
  const [message, setMessage] = useState<{ type: 'error' | 'ok'; text: string } | null>(null)

  const swapStations = () => {
    setFrom(to)
    setTo(from)
  }

  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!from || !to) {
      setMessage({ type: 'error', text: 'Vui lòng chọn ga đi và ga đến.' })
      return
    }
    if (from === to) {
      setMessage({ type: 'error', text: 'Ga đi và ga đến phải khác nhau.' })
      return
    }
    if (!departDate) {
      setMessage({ type: 'error', text: 'Vui lòng chọn ngày đi.' })
      return
    }
    if (tripType === 'round-trip' && (!returnDate || returnDate < departDate)) {
      setMessage({ type: 'error', text: 'Ngày về phải sau hoặc trùng ngày đi.' })
      return
    }
    setMessage({
      type: 'ok',
      text: `Đã ghi nhận tìm kiếm ${from} → ${to}. Danh sách chuyến tàu sẽ hiển thị ở màn hình kết quả.`,
    })
  }

  return (
    <div>
      <form onSubmit={handleSubmit} aria-label="Tìm chuyến tàu" noValidate>
        <div className="flex flex-wrap items-center gap-3 pb-4">
          <div
            role="radiogroup"
            aria-label="Loại hành trình"
            className="inline-flex rounded-lg border border-white/25 p-0.5"
          >
            {TRIP_TYPES.map((type) => {
              const checked = tripType === type.value
              return (
                <button
                  key={type.value}
                  type="button"
                  role="radio"
                  aria-checked={checked}
                  onClick={() => setTripType(type.value)}
                  className={cn(
                    'h-8 rounded-md px-3.5 text-sm font-medium transition-colors outline-none focus-visible:ring-2 focus-visible:ring-white/60',
                    checked ? 'bg-white text-navy' : 'text-white/80 hover:text-white',
                  )}
                >
                  {type.label}
                </button>
              )
            })}
          </div>

          <select
            aria-label="Loại chỗ"
            value={seatClass}
            onChange={(event) => setSeatClass(event.target.value)}
            className={selectClassName}
          >
            {SEAT_CLASSES.map((item) => (
              <option key={item}>{item}</option>
            ))}
          </select>

          <select
            aria-label="Số hành khách"
            value={passengers}
            onChange={(event) => setPassengers(event.target.value)}
            className={selectClassName}
          >
            {[1, 2, 3, 4, 5, 6].map((count) => (
              <option key={count} value={count}>
                {count} hành khách
              </option>
            ))}
          </select>
        </div>

        <div className="flex flex-col overflow-hidden rounded-xl bg-card text-card-foreground lg:flex-row lg:items-stretch">
          <div className="relative flex flex-1 flex-col divide-y sm:flex-row sm:divide-x sm:divide-y-0">
            <Field label="Ga đi" icon={MapPin}>
              <input
                list={listId}
                value={from}
                onChange={(event) => setFrom(event.target.value)}
                placeholder="Chọn ga đi"
                autoComplete="off"
                className={inputClassName}
              />
            </Field>
            <Field label="Ga đến" icon={MapPin} className="sm:pl-6">
              <input
                list={listId}
                value={to}
                onChange={(event) => setTo(event.target.value)}
                placeholder="Chọn ga đến"
                autoComplete="off"
                className={inputClassName}
              />
            </Field>
            <button
              type="button"
              onClick={swapStations}
              aria-label="Đổi ga đi và ga đến"
              className="absolute top-1/2 right-4 z-10 flex size-8 -translate-y-1/2 items-center justify-center rounded-full border bg-card text-primary outline-none hover:bg-primary-soft focus-visible:ring-2 focus-visible:ring-ring sm:right-auto sm:left-1/2 sm:-translate-x-1/2"
            >
              <ArrowLeftRight className="size-4 rotate-90 sm:rotate-0" aria-hidden="true" />
            </button>
            <datalist id={listId}>
              {STATIONS.map((station) => (
                <option key={station} value={station} />
              ))}
            </datalist>
          </div>

          <div className="flex flex-col divide-y border-t sm:flex-row sm:divide-x sm:divide-y-0 lg:border-t-0 lg:border-l">
            <Field label="Ngày đi" icon={CalendarDays}>
              <input
                type="date"
                value={departDate}
                min={today}
                onChange={(event) => setDepartDate(event.target.value)}
                className={inputClassName}
              />
            </Field>
            <Field label="Ngày về" icon={CalendarDays}>
              <input
                type="date"
                value={returnDate}
                min={departDate || today}
                disabled={tripType === 'one-way'}
                onChange={(event) => setReturnDate(event.target.value)}
                className={inputClassName}
              />
            </Field>
          </div>

          <div className="p-2 lg:border-l-0">
            <Button type="submit" size="lg" className="h-12 w-full px-6 text-base lg:h-full lg:min-h-12">
              <Search aria-hidden="true" />
              Tìm chuyến
            </Button>
          </div>
        </div>

        <p
          role="status"
          className={cn(
            'mt-3 min-h-5 text-sm',
            message?.type === 'error' ? 'font-medium text-warning-soft' : 'text-white/80',
          )}
        >
          {message?.text}
        </p>
      </form>

      <div className="flex flex-wrap items-center gap-2 pt-2">
        <span className="text-sm text-white/70">Tìm gần đây:</span>
        {RECENT_SEARCHES.map((item) => (
          <button
            key={`${item.from}-${item.to}`}
            type="button"
            onClick={() => {
              setFrom(item.from)
              setTo(item.to)
              setMessage(null)
            }}
            className="inline-flex h-8 items-center gap-1.5 rounded-full border border-white/25 px-3 text-sm text-white transition-colors outline-none hover:bg-white/10 focus-visible:ring-2 focus-visible:ring-white/60"
          >
            {item.from}
            <ArrowLeftRight className="size-3.5 text-white/60" aria-hidden="true" />
            {item.to}
          </button>
        ))}
      </div>
    </div>
  )
}
