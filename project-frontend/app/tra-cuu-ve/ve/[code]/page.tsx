import { TicketResult } from '@/components/tra-cuu-ve/ticket-result'

export default async function TicketDetailPage({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params
  return <TicketResult key={code} code={code} booking={false} />
}
