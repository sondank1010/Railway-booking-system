import type { RouteDetail, Seat, Vehicle } from './types'
export interface Schedule {
  stopSequence: number
  arriveAt: string
  departureAt: string
}
export interface Fare {
  originSequence: number
  destinationSequence: number
  seatClass: string
  amount: number
}
export function activeSeatClasses(seats: Seat[]) {
  return [
    ...new Set(
      seats.filter((seat) => seat.active).map((seat) => seat.seatClass),
    ),
  ].sort()
}
export function readiness(
  route: RouteDetail,
  vehicle: Vehicle | undefined,
  seats: Seat[],
) {
  if (!vehicle) throw new Error('Chọn phương tiện trước khi tiếp tục.')
  if (!route.isActive || vehicle.status !== 'ACTIVE')
    throw new Error('Tuyến và phương tiện phải đang hoạt động.')
  if (
    (route.transportType === 'RAILWAY' ? 'TRAIN' : 'BUS') !==
    vehicle.vehicleType
  )
    throw new Error('Loại phương tiện không phù hợp với tuyến.')
  if (route.stops.length < 2)
    throw new Error(
      'Tuyến cần ít nhất hai điểm dừng. Hãy cấu hình tuyến trước.',
    )
  const active = seats.filter((seat) => seat.active)
  if (!active.length)
    throw new Error(
      'Phương tiện chưa có ghế mẫu hoạt động. Hãy cấu hình toa và ghế trước.',
    )
  const labels = new Set<string>()
  for (const seat of active) {
    if (!seat.seatLabel?.trim() || !seat.seatClass?.trim())
      throw new Error('Ghế mẫu phải có nhãn và hạng ghế.')
    if (labels.has(seat.seatLabel))
      throw new Error(
        `Trùng nhãn ghế ${seat.seatLabel} giữa các khu vực. Đổi nhãn ghế trước khi tạo chuyến.`,
      )
    labels.add(seat.seatLabel)
  }
}
export function validateSchedules(schedules: Schedule[]) {
  let previousDeparture = 0
  for (let i = 0; i < schedules.length; i++) {
    const stop = schedules[i]
    const arrival = stop.arriveAt ? Date.parse(`${stop.arriveAt}+07:00`) : 0
    const departure = stop.departureAt
      ? Date.parse(`${stop.departureAt}+07:00`)
      : 0
    if ((i > 0 && !arrival) || (i < schedules.length - 1 && !departure))
      throw new Error(`Nhập đủ giờ cho điểm dừng ${i + 1}.`)
    if (i > 0 && arrival <= previousDeparture)
      throw new Error(`Giờ đến điểm ${i + 1} phải sau giờ rời điểm trước.`)
    if (arrival && departure && departure < arrival)
      throw new Error(`Giờ đi điểm ${i + 1} không được trước giờ đến.`)
    previousDeparture = departure
  }
}
export function fareKey(
  origin: number,
  destination: number,
  seatClass: string,
) {
  return `${origin}:${destination}:${seatClass}`
}
export function buildFares(
  schedules: Schedule[],
  classes: string[],
  amounts: Record<string, string>,
): Fare[] {
  const fares: Fare[] = []
  for (let i = 0; i < schedules.length; i++)
    for (let j = i + 1; j < schedules.length; j++)
      for (const seatClass of classes) {
        const originSequence = schedules[i].stopSequence,
          destinationSequence = schedules[j].stopSequence
        const raw =
          amounts[fareKey(originSequence, destinationSequence, seatClass)]
        if (!raw?.trim()) continue
        if (!/^\d{1,10}(\.\d{1,2})?$/.test(raw) || Number(raw) < 0.01)
          throw new Error(
            'Giá vé phải lớn hơn 0, tối đa 10 chữ số phần nguyên và 2 chữ số thập phân.',
          )
        fares.push({
          originSequence,
          destinationSequence,
          seatClass,
          amount: Number(raw),
        })
      }
  if (!fares.length)
    throw new Error(
      'Cần ít nhất một giá vé. Những chặng để trống giá sẽ không được cấu hình bán vé.',
    )
  return fares
}
