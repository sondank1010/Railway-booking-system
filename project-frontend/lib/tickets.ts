export interface TicketInfo {
  ticketCode: string
  bookingCode: string
  passengerName: string
  vehicleType: 'TRAIN' | 'BUS'
  vehicleName: string
  tripCode: string
  originStation: string
  destinationStation: string
  departureAt: string | null
  arrivalAt: string | null
  sectionCode: string | null
  seatLabel: string
  seatType: string
  priceAmount: number
  status: string
}
export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'EXPIRED' | 'CANCELLED'
export interface LookupResult { bookingCode: string; bookingStatus: BookingStatus; tickets: TicketInfo[] }
export async function lookupTickets(code: string, contact?: string, signal?: AbortSignal): Promise<LookupResult> {
  const response = await fetch('/api/tickets/lookup', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ code, contact }), cache: 'no-store', signal,
  })
  const data = await response.json()
  if (!response.ok) throw new Error(data.message ?? 'Không thể tra cứu vé.')
  return data
}
// Guest verification stays in this tab; ticket data is always read from the API.
export function rememberContact(result: LookupResult, contact: string) {
  for (const code of [result.bookingCode, ...result.tickets.map(ticket => ticket.ticketCode)]) {
    sessionStorage.setItem(`ticket-contact:${code}`, contact)
  }
}
export function ticketDate(value: string | null) {
  return value ? new Intl.DateTimeFormat('vi-VN', {
    dateStyle: 'short', timeStyle: 'short', timeZone: 'Asia/Ho_Chi_Minh',
  }).format(new Date(value)) : 'Chưa có lịch'
}
export function ticketPrice(value: number) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(value)
}
