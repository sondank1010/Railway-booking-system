# Hợp Đồng API & Định Nghĩa Kiểu Dữ Liệu (API Contracts & Types)

Tài liệu này cung cấp toàn bộ các định nghĩa TypeScript Interfaces, Enums và danh mục endpoint của 10 Controller Backend Spring Boot, làm cơ sở để Frontend gọi API chính xác và an toàn kiểu dữ liệu (Type-Safe).

---

## 1. Hệ thống Enums Chuẩn Backend

Mọi Enum dưới đây phản ánh 100% các file Enum Java trong `dev.sondank.projectbackend.model.enums`:

```typescript
// Trạng thái chuyến đi
export type TripStatus = 'SCHEDULED' | 'BOARDING' | 'DEPARTED' | 'ARRIVED' | 'CANCELLED'

// Trạng thái đơn đặt chỗ (Booking)
export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'EXPIRED'

// Trạng thái vé (Ticket)
export type TicketStatus = 'HELD' | 'CONFIRMED' | 'RELEASED'

// Trạng thái thanh toán (Payment)
export type PaymentStatus = 'PENDING' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED'

// Loại hành khách (chú ý chữ số nhiều CHILDREN theo Backend)
export type PassengerType = 'ADULT' | 'CHILDREN'

// Loại phương tiện
export type VehicleType = 'TRAIN' | 'BUS'

// Trạng thái phương tiện
export type VehicleStatus = 'ACTIVE' | 'MAINTENANCE' | 'RETIRED'

// Loại toa / khoang của phương tiện
export type VehicleSectionType = 'COACH' | 'FLOOR' | 'CABIN'

// Loại ghế
export type SeatType = 'SEAT' | 'BED'

// Trạng thái ghế trong chuyến
export type TripSeatStatus = 'ACTIVE' | 'BLOCKED'

// Loại nhà ga / bến bãi
export type StationType = 'RAILWAY' | 'BUS' | 'MIXED'

// Loại hình vận tải của tuyến đường
export type TransportType = 'RAILWAY' | 'BUS'

// Vai trò người dùng
export type AppUserRole = 'USER' | 'ADMIN'

// Trạng thái tài khoản người dùng
export type AppUserStatus = 'ACTIVE' | 'LOCKED' | 'INACTIVE'
```

---

## 2. Các Interface DTO Chi Tiết

### 2.1. Phân hệ Ga & Tuyến đường (`Station` & `Route`)

```typescript
// Ga / Bến xe
export interface StationResponse {
  id: string
  code: string
  name: string
  stationType: StationType
  address?: string
  city: string
  isActive: boolean
  createdAt: string
  updatedAt: string
}

// Tuyến đường tóm tắt
export interface RouteResponse {
  id: string
  code: string
  name: string
  transportType: TransportType
  description?: string
  isActive: boolean
  createdAt: string
  updatedAt: string
}

// Điểm dừng trong tuyến đường
export interface RouteStopResponse {
  id: string
  routeId: string
  station: {
    id: string
    code: string
    name: string
    city: string
  }
  stopSequence: number
}

// Chi tiết tuyến đường kèm trạm dừng
export interface RouteDetailResponse {
  id: string
  code: string
  name: string
  transportType: TransportType
  description?: string
  isActive: boolean
  createdAt: string
  updatedAt: string
  stops: RouteStopResponse[]
}
```

---

### 2.2. Phân hệ Chuyến đi (`Trip`)

```typescript
// Chuyến đi
export interface TripResponse {
  id: string
  tripCode: string
  routeId: string
  vehicleId: string
  departureAt: string // ISO OffsetDateTime (ví dụ: "2026-10-25T06:00:00+07:00")
  arrivalAt: string
  status: TripStatus
  bookingOpenAt?: string
  bookingCloseAt?: string
  createdAt: string
  updatedAt: string
}

// Phân trang Spring Data Page<T>
export interface PageResponse<T> {
  content: T[]
  pageable: {
    pageNumber: number
    pageSize: number
    sort: {
      sorted: boolean
      unsorted: boolean
      empty: boolean
    }
  }
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
  empty: boolean
}
```

---

### 2.3. Phân hệ Phương tiện & Toa xe & Ghế (`Vehicle` & `Seats`)

```typescript
// Phương tiện (Đoàn tàu hoặc Xe khách)
export interface VehicleResponse {
  id: string
  code: string
  name: string
  vehicleType: VehicleType
  status: VehicleStatus
  totalSeats: number
  createdAt: string
  updatedAt: string
}

// Toa xe / Khoang
export interface VehicleSectionResponse {
  id: string
  vehicleId: string
  code: string
  name: string
  sectionType: VehicleSectionType
  displayOrder: number
}

// Danh sách các toa xe của 1 phương tiện
export interface SectionsResponse {
  vehicle: VehicleResponse
  sections: PageResponse<VehicleSectionResponse>
}

// Ghế trong toa xe
export interface SeatResponse {
  id: string
  sectionId: string
  seatLabel: string
  seatClass: string
  seatType: SeatType
  rowNumber: number
  columnNumber: number
  active: boolean
}

// Danh sách ghế kèm thông tin toa
export interface SeatsResponse {
  section: VehicleSectionResponse
  seats: PageResponse<SeatResponse>
}
```

---

### 2.4. Phân hệ Đặt chỗ & Vé (`Booking` & `Ticket`)

```typescript
// Yêu cầu hành khách khi tạo booking
export interface PassengerRequest {
  tripSeatId: string
  firstName: string
  lastName: string
  identityNumber: string
  passengerType: PassengerType
  phone?: string | null
  email?: string | null
}

// Yêu cầu tạo booking
export interface BookingCreateRequest {
  tripId: string
  originStopId: string       // ID của trip_stop, không phải station.id
  destinationStopId: string  // ID của trip_stop
  passengers: PassengerRequest[]
}

// Thông tin hành khách snapshot trong đơn
export interface PassengerDetail {
  id: string
  firstName: string
  lastName: string
  identityNumber: string
  passengerType: PassengerType
  phone?: string | null
  email?: string | null
  createdAt: string
}

// Chi tiết vé điện tử (Ticket)
export interface TicketDetail {
  id: string
  passengerId: string
  tripId: string
  tripSeatId: string
  originStopId: string
  destinationStopId: string
  originSequence: number
  destinationSequence: number
  seatLabel: string
  priceAmount: number
  status: TicketStatus
  heldUntil?: string | null
  createdAt: string
  updatedAt?: string | null
  ticketCode: string // Định dạng: "TK-000001"
}

// Chi tiết đơn hàng đầy đủ
export interface BookingDetailResponse {
  id: string
  bookingCode: string // Định dạng: "BK-000001"
  userId: string
  status: BookingStatus
  totalAmount: number
  expiresAt?: string | null // Thời điểm hết hạn giữ chỗ (15 phút)
  confirmedAt?: string | null
  createdAt: string
  updatedAt?: string | null
  passengers: PassengerDetail[]
  tickets: TicketDetail[]
}

// Tóm tắt đơn hàng của tôi
export interface BookingShortResponse {
  id: string
  bookingCode: string
  userId: string
  status: BookingStatus
  totalAmount: number
  expiresAt?: string | null
  confirmedAt?: string | null
  createdAt: string
  updatedAt?: string | null
}
```

---

### 2.5. Phân hệ Thanh toán (`Payment`)

```typescript
// Yêu cầu tạo thanh toán
export interface PaymentCreateRequest {
  provider: string // Ví dụ: "MOCK_PAY", "VNPAY", "VIETQR"
  amount: number
}

// Kết quả thanh toán
export interface PaymentResponse {
  id: string
  bookingId: string
  provider: string
  amount: number
  status: PaymentStatus
  failureReason?: string | null
  paidAt?: string | null
  createdAt: string
  updatedAt: string
}
```

---

### 2.6. Phân hệ Người dùng (`AppUser`)

```typescript
// Yêu cầu tạo tài khoản
export interface AppUserCreateRequest {
  externalSubject?: string | null
  email: string
  phone?: string | null
  firstName: string
  lastName: string
  status?: AppUserStatus
}

// Cập nhật thông tin cá nhân
export interface AppUserUpdateRequest {
  email?: string
  phone?: string
  firstName?: string
  lastName?: string
}

// Thông tin người dùng
export interface AppUserResponse {
  id: string
  externalSubject?: string
  email: string
  phone?: string
  firstName: string
  lastName: string
  status: AppUserStatus
  role: AppUserRole
  createdAt: string
  updatedAt: string
}
```

---

## 3. Bảng Ánh Xạ Danh Mục 10 Controller & Endpoints

| Controller | HTTP Method | Path | Request Body / Params | Response | Headers |
|------------|-------------|------|------------------------|----------|---------|
| **Trip** | `GET` | `/api/v1/trips` | `trip_code`, `route_id`, `vehicle_id`, `status`, `departure_from`, `departure_to`, `page`, `size` | `PageResponse<TripResponse>` | - |
| **Trip** | `GET` | `/api/v1/trips/{id}` | Path: `id` (UUID) | `TripResponse` | - |
| **Route** | `GET` | `/api/v1/routes` | `code`, `isActive` | `RouteResponse[]` | - |
| **Route** | `GET` | `/api/v1/routes/{id}` | Path: `id` (UUID) | `RouteDetailResponse` | - |
| **Station** | `GET` | `/api/v1/stations` | `keyword`, `city`, `status`, `code`, `page`, `size` | `PageResponse<StationResponse>` | - |
| **Station** | `GET` | `/api/v1/stations/{id}` | Path: `id` (UUID) | `StationResponse` | - |
| **Vehicle** | `GET` | `/api/v1/vehicles` | `status`, `vehicleType`, `code`, `keyword`, `page`, `size` | `PageResponse<VehicleResponse>` | - |
| **Vehicle** | `GET` | `/api/v1/vehicles/{id}` | Path: `id` (UUID) | `VehicleResponse` | - |
| **Vehicle** | `GET` | `/api/v1/vehicles/{id}/sections`| Path: `id`, `page`, `size` | `SectionsResponse` | - |
| **Section** | `GET` | `/api/v1/vehicle-sections/{id}/seats` | Path: `id`, `seatLabel`, `seatClass`, `seatType`, `active` | `SeatsResponse` | - |
| **Booking** | `POST` | `/api/v1/bookings/create` | Body: `BookingCreateRequest` | `BookingDetailResponse` | `X-User-Id` |
| **Booking** | `GET` | `/api/v1/bookings/me` | - | `BookingShortResponse[]` | `X-User-Id` |
| **Booking** | `GET` | `/api/v1/bookings/{id}` | Path: `id` | `BookingDetailResponse` | `X-User-Id` |
| **Booking** | `POST` | `/api/v1/bookings/{id}/cancel` | Path: `id` | `BookingDetailResponse` | `X-User-Id` |
| **Booking** | `GET` | `/api/v1/bookings/{id}/payments` | Path: `id` | `PaymentResponse[]` | - |
| **Booking** | `POST` | `/api/v1/bookings/{id}/payments` | Path: `id`, Body: `PaymentCreateRequest` | `PaymentResponse` | `X-User-Id` |
| **Payment** | `GET` | `/api/v1/payments/{id}` | Path: `id` | `PaymentResponse` | - |
| **Payment** | `POST` | `/api/v1/payments/{id}/mock-success` | Path: `id` | `PaymentResponse` | `X-User-Id` |
| **Payment** | `POST` | `/api/v1/payments/{id}/cancel` | Path: `id` | `PaymentResponse` | `X-User-Id` |
| **Ticket** | `GET` | `/api/v1/tickets/me` | - | `TicketDetail[]` | `X-User-Id` |
| **Ticket** | `GET` | `/api/v1/tickets/{id}` | Path: `id` | `TicketDetail` | `X-User-Id` |
| **Ticket** | `GET` | `/api/v1/tickets/by-code/{code}` | Path: `code` (VD: `TK-000001`) | `TicketDetail` | `X-User-Id` |
| **AppUser** | `GET` | `/api/v1/app-users` | `email`, `status` | `AppUserResponse[]` | - |
| **AppUser** | `POST` | `/api/v1/app-users` | Body: `AppUserCreateRequest` | `AppUserResponse` | - |
| **AppUser** | `GET` | `/api/v1/app-users/{id}` | Path: `id` | `AppUserResponse` | - |
| **AppUser** | `PATCH` | `/api/v1/app-users/{id}` | Path: `id`, Body: `AppUserUpdateRequest` | `AppUserResponse` | - |

---

## 4. Cấu Trúc Khách Hàng API (`lib/api-client.ts`)

Mẫu implementation API Client đề xuất cho Frontend:

```typescript
const BASE_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080'

// Lấy user ID hiện tại từ LocalStorage (hoặc cookie)
export function getCurrentUserId(): string | null {
  if (typeof window === 'undefined') return null
  return localStorage.getItem('railgo_user_id')
}

export async function apiClient<T>(
  endpoint: string,
  options: RequestInit = {}
): Promise<T> {
  const headers = new Headers(options.headers || {})
  
  if (!headers.has('Content-Type') && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json')
  }

  // Tự động gán Header X-User-Id nếu có phiên làm việc
  const userId = getCurrentUserId()
  if (userId && !headers.has('X-User-Id')) {
    headers.set('X-User-Id', userId)
  }

  const response = await fetch(`${BASE_URL}${endpoint}`, {
    ...options,
    headers,
  })

  if (!response.ok) {
    let errorDetail = ''
    try {
      const errorJson = await response.json()
      errorDetail = errorJson.message || errorJson.error || JSON.stringify(errorJson)
    } catch {
      errorDetail = await response.text()
    }

    const error = new Error(errorDetail || `HTTP Error ${response.status}`)
    ;(error as any).status = response.status
    throw error
  }

  if (response.status === 204) {
    return {} as T
  }

  return response.json()
}
```
