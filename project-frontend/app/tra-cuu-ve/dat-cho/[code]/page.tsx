import { TicketResult } from '@/components/tra-cuu-ve/ticket-result'

export default async function BookingTicketsPage({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params
  return <TicketResult key={code} code={code} booking />
}
