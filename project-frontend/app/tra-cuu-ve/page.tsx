import type { Metadata } from 'next'
import { TicketLookup } from '@/components/tra-cuu-ve/ticket-lookup'

export const metadata: Metadata = {
  title: 'Tra cứu vé nhanh | RailGo',
  description:
    'Tra cứu vé tàu hỏa và xe khách, xem chỗ ngồi và lịch trình bằng mã vé hoặc mã đặt chỗ.',
}

export default function TicketLookupPage() {
  return (
    <main className="min-h-[calc(100vh-4rem-12rem)] flex items-center justify-center bg-background px-4 py-8 sm:px-6 sm:py-14">
      <TicketLookup />
    </main>
  )
}
