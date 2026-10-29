'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { Search, ShieldCheck, Ticket, Train, Loader2 } from 'lucide-react'
import { useAuth } from '@/components/auth/auth-provider'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { lookupTickets, rememberContact } from '@/lib/tickets'

export function TicketLookup() {
  const { session, error: sessionError, reload } = useAuth()
  const router = useRouter()
  const [code, setCode] = useState('')
  const [contact, setContact] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const authenticated = session?.status === 'authenticated'

  async function search(event: React.FormEvent) {
    event.preventDefault()
    setError(null)
    const value = code.trim().toUpperCase()
    if (!/^(TK|BK)-[0-9]{6,19}$/.test(value)) {
      setError('Vui lòng nhập mã vé TK-… hoặc mã đặt chỗ BK-… hợp lệ.')
      return
    }
    if (!authenticated && !contact.trim()) {
      setError('Vui lòng nhập email hoặc số điện thoại của người đặt vé.')
      return
    }
    setLoading(true)
    try {
      const result = await lookupTickets(value, authenticated ? undefined : contact.trim())
      if (!authenticated) rememberContact(result, contact.trim())
      router.push(`/tra-cuu-ve/${value.startsWith('BK-') ? 'dat-cho' : 've'}/${encodeURIComponent(value)}`)
    } catch (error) {
      setError(error instanceof Error ? error.message : 'Không thể tra cứu. Vui lòng thử lại.')
    } finally {
      // Navigation can preserve this form's state for Back/Forward.
      setLoading(false)
    }
  }

  return (
    <div className="mx-auto w-full max-w-4xl overflow-hidden rounded-2xl border border-border/60 bg-card shadow-lg md:grid md:grid-cols-[1fr_1.3fr]">
      <div className="flex flex-col justify-between bg-navy p-8 text-white sm:p-10">
        <div>
          <div className="inline-flex size-12 items-center justify-center rounded-xl bg-white/15"><Train className="size-6" /></div>
          <h1 className="mt-6 text-3xl font-bold">Tìm vé nhanh</h1>
          <p className="mt-3 text-sm leading-relaxed text-white/85">Tra cứu vé tàu hỏa và xe khách, xem hành khách, chỗ ngồi và lịch trình của bạn.</p>
        </div>
        <div className="mt-8 space-y-3 border-t border-white/20 pt-6 text-xs text-white/90">
          <p className="flex gap-2"><Ticket className="size-4 shrink-0" />Mã đặt chỗ: xem tất cả vé trong cùng booking</p>
          <p className="flex gap-2"><Search className="size-4 shrink-0" />Mã vé: mở trực tiếp thông tin chi tiết</p>
          <p className="flex gap-2"><ShieldCheck className="size-4 shrink-0" />{authenticated ? 'Tra cứu vé thuộc tài khoản của bạn' : 'Xác minh bằng email hoặc SĐT người đặt vé'}</p>
        </div>
      </div>
      <div className="flex flex-col justify-center p-8 sm:p-10">
        <h2 className="text-xl font-bold">Nhập thông tin vé</h2>
        <p className="mt-1 mb-6 text-sm text-muted-foreground">{authenticated ? 'Bạn đã đăng nhập, chỉ cần nhập mã vé hoặc mã đặt chỗ.' : 'Nhập mã và thông tin liên hệ của người đặt vé.'}</p>
        <form onSubmit={search} className="space-y-5">
          <div className="space-y-2">
            <Label htmlFor="ticket-code">Mã vé hoặc mã đặt chỗ</Label>
            <Input id="ticket-code" value={code} onChange={event => setCode(event.target.value.toUpperCase())} required maxLength={22} placeholder="TK-… hoặc BK-…" className="h-11 font-mono uppercase" />
          </div>
          {session && !authenticated && <div className="space-y-2">
            <Label htmlFor="contact-info">Số điện thoại hoặc email người đặt vé</Label>
            <Input id="contact-info" value={contact} onChange={event => setContact(event.target.value)} required maxLength={255} placeholder="Thông tin liên hệ của người đặt" className="h-11" />
          </div>}
          {!session && <p role="status" className="text-sm text-muted-foreground">{sessionError ?? 'Đang kiểm tra đăng nhập…'}</p>}
          {!session && sessionError && <Button type="button" variant="outline" onClick={() => void reload()}>Thử lại</Button>}
          {error && <p role="alert" className="rounded-lg bg-destructive/10 p-3 text-sm text-destructive">{error}</p>}
          <div className="flex justify-end"><Button type="submit" disabled={loading || !session} className="h-11 gap-2 px-6">{loading ? <Loader2 className="size-4 animate-spin" /> : <Search className="size-4" />}{loading ? 'Đang tìm…' : 'Tìm vé'}</Button></div>
        </form>
      </div>
    </div>
  )
}
