export type TripStatus = 'SCHEDULED' | 'BOARDING' | 'DEPARTED' | 'ARRIVED' | 'CANCELLED'
export interface Trip {
  id: string
  tripCode: string
  routeId: string
  departureAt: string
  arrivalAt: string
  status: TripStatus
}
export interface Route {
  id: string
  name: string
  transportType: 'RAILWAY' | 'BUS'
}
export interface DepartureData {
  trips: Trip[]
  routes: Route[]
  last: boolean
}
