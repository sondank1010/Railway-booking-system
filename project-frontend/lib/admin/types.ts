export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  last: boolean
}
export interface Vehicle {
  id: string
  code: string
  name: string
  operator: string
  vehicleType: 'TRAIN' | 'BUS'
  status: string
}
export interface Section {
  id: string
  vehicleId: string
  code: string
  name: string
  sectionType: string
  displayOrder: number
}
export interface Seat {
  id: string
  sectionId: string
  seatLabel: string
  seatClass: string
  seatType: string
  rowNumber: number | null
  columnNumber: number | null
  active: boolean
}
export interface Station {
  id: string
  code: string
  name: string
  city: string
  address: string
  stationType: string
  isActive: boolean
}
export interface Route {
  id: string
  code: string
  name: string
  transportType: string
  description: string
  isActive: boolean
}
export interface RouteStop {
  id: string
  station: { code: string; name: string }
  stopSequence: number
}
export interface RouteDetail extends Route {
  stops: RouteStop[]
}
export interface Trip {
  id: string
  tripCode: string
  routeId: string
  vehicleId: string
  departureAt: string
  arrivalAt: string
  status: string
  bookingOpenAt: string | null
  bookingCloseAt: string | null
}
export const labels: Record<string, string> = {
  TRAIN: 'Tàu hỏa',
  BUS: 'Xe khách',
  RAILWAY: 'Đường sắt',
  MIXED: 'Kết hợp',
  ACTIVE: 'Hoạt động',
  INACTIVE: 'Ngừng hoạt động',
  MAINTENANCE: 'Bảo trì',
  COACH: 'Toa',
  FLOOR: 'Tầng',
  CABIN: 'Khoang',
  SEAT: 'Ghế ngồi',
  BED: 'Giường nằm',
  SCHEDULED: 'Đã lên lịch',
  BOARDING: 'Đang đón khách',
  DEPARTED: 'Đã khởi hành',
  ARRIVED: 'Đã đến',
  CANCELLED: 'Đã hủy',
}
export function label(value: string) {
  return labels[value] ?? value
}
