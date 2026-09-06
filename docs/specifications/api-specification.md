# Railway & Bus Booking System — API Specification

## 1. Quy ước chung

Base URL:

```text
/api/v1
```

Header chung:

```http
Content-Type: application/json
Accept: application/json
```

### Parameter là gì?

- Path parameter: nằm trong URL và xác định một resource cụ thể. Ví dụ `/vehicles/{vehicleId}`.
- Query parameter: nằm sau dấu `?`, dùng để lọc/sắp xếp/phân trang. Ví dụ `?page=0&size=20`.
- Header: metadata đi kèm request. `X-User-Id` là mock identity trong giai đoạn chưa có authentication.
- Body: JSON chứa dữ liệu tạo/cập nhật. GET thường không có body.

Ví dụ đầy đủ:

```http
POST /api/v1/bookings?dryRun=false
X-User-Id: 4f5b2f0d-7d1a-4a3d-9a7e-123456789abc
X-Idempotency-Key: booking-demo-0001
Content-Type: application/json

{
  "tripId": "9c7e2f10-6a0a-4a80-bf11-123456789abc",
  "items": [
    { "seatId": "0a1b2c3d-4e5f-6789-abcd-123456789abc", "passengerName": "Nguyen Van A" }
  ]
}
```

`X-User-Id` không phải security thật. Server chỉ dùng nó để tìm mock user. Không dùng cơ chế này khi deploy production.

`X-Idempotency-Key` giúp retry cùng một request không tạo thêm booking. Cùng key phải đi cùng cùng payload; payload khác thì trả 409.

## 2. Response format

Resource đơn:

```json
{
  "id": "uuid",
  "createdAt": "2026-09-06T10:15:30Z",
  "updatedAt": "2026-09-06T10:15:30Z"
}
```

Collection:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Quy ước phân trang: `page` bắt đầu từ 0; `size` mặc định 20, tối đa 100. Sorting dùng `sort=field,asc`.

## 3. Vehicle API

### `POST /vehicles`

Tạo vehicle. Admin mock hoặc service nội bộ gọi endpoint này.

Request:

```json
{
  "code": "TRAIN-SE-001",
  "name": "SE Express 1",
  "vehicleType": "TRAIN",
  "status": "ACTIVE",
  "description": "Vietnam railway passenger train"
}
```

Response `201`:

```json
{
  "id": "uuid",
  "code": "TRAIN-SE-001",
  "name": "SE Express 1",
  "vehicleType": "TRAIN",
  "status": "ACTIVE",
  "description": "Vietnam railway passenger train"
}
```

### `GET /vehicles/{vehicleId}`

Path: `vehicleId` — UUID của vehicle.

### `GET /vehicles`

Query: `page`, `size`, `sort`, `status`, `vehicleType`, `keyword`.

### `PATCH /vehicles/{vehicleId}`

Body chỉ chứa field cần sửa:

```json
{ "name": "SE Express 1 Updated", "status": "INACTIVE" }
```

### `DELETE /vehicles/{vehicleId}`

Trả `204`; trả `409` nếu vehicle đang được tham chiếu.

### `GET /vehicles/{vehicleId}/sections`

Lấy các section theo vehicle; query hỗ trợ `page`, `size`, `sort`.

## 4. Vehicle Section API

### `POST /vehicles/{vehicleId}/sections`

Request:

```json
{
  "code": "CAR-01",
  "name": "Coach 01",
  "sectionType": "COACH",
  "displayOrder": 1,
  "status": "ACTIVE"
}
```

### `GET /vehicle-sections/{sectionId}`

Lấy section theo UUID.

### `GET /vehicles/{vehicleId}/sections`

Danh sách section của vehicle.

### `PATCH /vehicle-sections/{sectionId}`

Request:

```json
{ "name": "Coach 01 - Sleeper", "displayOrder": 1 }
```

### `DELETE /vehicle-sections/{sectionId}`

Không xóa nếu đã có seat hoặc đã được tham chiếu; có thể chuyển `status` sang `INACTIVE`.

## 5. Seat API

### `POST /vehicle-sections/{sectionId}/seats`

Request:

```json
{
  "code": "A01",
  "seatType": "SEAT",
  "rowNumber": 1,
  "columnNumber": 1,
  "displayOrder": 1,
  "status": "ACTIVE"
}
```

### `GET /vehicle-sections/{sectionId}/seats`

Query: `page`, `size`, `sort`, `status`, `seatType`.

### `GET /seats/{seatId}`

Lấy seat theo UUID.

### `PATCH /seats/{seatId}`

Request:

```json
{ "seatType": "VIP", "status": "ACTIVE" }
```

### `DELETE /seats/{seatId}`

Trả `409` nếu seat đã được booking hoặc tham chiếu lịch sử.

## 6. Station API

### `POST /stations`

Request:

```json
{
  "code": "HNI",
  "name": "Ha Noi Station",
  "city": "Ha Noi",
  "address": "120 Le Duan",
  "status": "ACTIVE"
}
```

### `GET /stations/{stationId}`

### `GET /stations`

Query: `page`, `size`, `sort`, `keyword`, `city`, `status`.

### `PATCH /stations/{stationId}`

Request:

```json
{ "name": "Ha Noi Railway Station", "address": "120 Le Duan" }
```

### `DELETE /stations/{stationId}`

Không xóa station đang thuộc route hoặc trip.

## 7. Route và Route Stop API

### `POST /routes`

Tạo route với danh sách stop trong một transaction.

Request:

```json
{
  "code": "HNI-SGN",
  "name": "Ha Noi - Sai Gon",
  "status": "ACTIVE",
  "stops": [
    { "stationId": "uuid-hni", "stopOrder": 1, "arrivalOffsetMinutes": 0, "departureOffsetMinutes": 0 },
    { "stationId": "uuid-dng", "stopOrder": 2, "arrivalOffsetMinutes": 960, "departureOffsetMinutes": 975 },
    { "stationId": "uuid-sgn", "stopOrder": 3, "arrivalOffsetMinutes": 1920, "departureOffsetMinutes": 1920 }
  ]
}
```

### `GET /routes/{routeId}`

Response nên bao gồm route và stops đã sort theo `stopOrder`.

### `GET /routes`

Query: `page`, `size`, `sort`, `keyword`, `status`, `originStationId`, `destinationStationId`.

### `PATCH /routes/{routeId}`

Chỉ sửa metadata route. Với stop nên dùng endpoint thay thế toàn bộ hoặc endpoint riêng để tránh cập nhật nửa chừng.

### `PUT /routes/{routeId}/stops`

Thay thế danh sách stop atomically.

Request:

```json
{
  "stops": [
    { "stationId": "uuid-hni", "stopOrder": 1, "arrivalOffsetMinutes": 0, "departureOffsetMinutes": 0 },
    { "stationId": "uuid-sgn", "stopOrder": 2, "arrivalOffsetMinutes": 1920, "departureOffsetMinutes": 1920 }
  ]
}
```

### `DELETE /routes/{routeId}`

Không xóa route đã có trip; chuyển inactive nếu cần.

## 8. Trip API

### `POST /trips`

Request:

```json
{
  "routeId": "uuid-route",
  "vehicleId": "uuid-vehicle",
  "departureTime": "2026-10-01T07:00:00+07:00",
  "arrivalTime": "2026-10-02T07:00:00+07:00",
  "status": "SCHEDULED"
}
```

### `GET /trips/{tripId}`

Trả trip, route summary, vehicle summary và trạng thái.

### `GET /trips`

Query: `originStationId`, `destinationStationId`, `departureDate`, `status`, `page`, `size`, `sort`.

### `PATCH /trips/{tripId}`

Chỉ cho sửa các field phù hợp với trạng thái hiện tại.

### `PATCH /trips/{tripId}/status`

Request:

```json
{ "status": "BOARDING" }
```

Trả `409` khi chuyển trạng thái không hợp lệ.

### `GET /trips/{tripId}/seat-availability`

Response:

```json
{
  "tripId": "uuid-trip",
  "seats": [
    { "seatId": "uuid-seat", "code": "A01", "status": "AVAILABLE" },
    { "seatId": "uuid-seat-2", "code": "A02", "status": "BOOKED" }
  ]
}
```

## 9. Mock App User API

### `POST /app-users`

Request:

```json
{
  "email": "user@example.com",
  "fullName": "Nguyen Van A",
  "phone": "0900000000",
  "status": "ACTIVE"
}
```

### `GET /app-users/{userId}`

### `GET /app-users`

Query: `page`, `size`, `sort`, `keyword`, `status`.

### `PATCH /app-users/{userId}`

### `DELETE /app-users/{userId}`

Trong giai đoạn mock, request booking phải gửi `X-User-Id` là ID tồn tại.

## 10. Booking API

### `POST /bookings`

Headers bắt buộc:

```http
X-User-Id: uuid-app-user
X-Idempotency-Key: unique-client-key
```

Request:

```json
{
  "tripId": "uuid-trip",
  "items": [
    {
      "seatId": "uuid-seat",
      "passengerName": "Nguyen Van A",
      "passengerDocumentNo": "012345678901"
    }
  ]
}
```

Server tự lấy user từ header, kiểm tra seat thuộc vehicle, tính giá và tạo booking `PENDING`.

Response `201`:

```json
{
  "id": "uuid-booking",
  "bookingCode": "BK-20261001-000001",
  "userId": "uuid-user",
  "tripId": "uuid-trip",
  "status": "PENDING",
  "totalAmount": 250000,
  "currency": "VND",
  "items": [
    { "seatId": "uuid-seat", "seatCode": "A01", "passengerName": "Nguyen Van A", "price": 250000 }
  ]
}
```

### `GET /bookings/{bookingId}`

Header `X-User-Id`; chỉ owner hoặc admin mock được xem.

### `GET /bookings/me`

Header `X-User-Id`. Query: `status`, `page`, `size`, `sort`.

### `POST /bookings/{bookingId}/cancel`

Header `X-User-Id`; body tùy chọn:

```json
{ "reason": "Change of plan" }
```

### `POST /bookings/{bookingId}/confirm`

Chỉ dùng nội bộ/payment flow; không cho client tự xác nhận nếu payment chưa success.

## 11. Payment API

### `POST /bookings/{bookingId}/payments`

Header `X-User-Id`.

Request:

```json
{
  "method": "MOCK_CARD",
  "amount": 250000,
  "currency": "VND"
}
```

Server phải đối chiếu amount với booking; không tin amount do client gửi.

Response `201`:

```json
{
  "id": "uuid-payment",
  "bookingId": "uuid-booking",
  "status": "PENDING",
  "method": "MOCK_CARD",
  "amount": 250000,
  "currency": "VND"
}
```

### `POST /payments/{paymentId}/mock-success`

Chỉ cho development/admin mock. Không idempotently tạo payment mới; chỉ chuyển payment pending sang success.

Response:

```json
{
  "paymentId": "uuid-payment",
  "paymentStatus": "SUCCESS",
  "bookingStatus": "CONFIRMED",
  "ticketId": "uuid-ticket"
}
```

### `GET /payments/{paymentId}`

### `GET /bookings/{bookingId}/payments`

## 12. Ticket API

### `GET /tickets/{ticketId}`

Header `X-User-Id`.

### `GET /tickets/me`

Header `X-User-Id`; query `status`, `page`, `size`, `sort`.

### `GET /tickets/by-code/{ticketCode}`

Tra cứu ticket theo public code; trong production cần rule quyền phù hợp.

Response:

```json
{
  "id": "uuid-ticket",
  "ticketCode": "TK-20261001-000001",
  "bookingId": "uuid-booking",
  "tripId": "uuid-trip",
  "passengerName": "Nguyen Van A",
  "seatCode": "A01",
  "status": "ISSUED",
  "issuedAt": "2026-09-06T10:20:00Z"
}
```

## 13. Error codes tối thiểu

```json
{
  "RESOURCE_NOT_FOUND": "Không tìm thấy resource.",
  "DUPLICATE_RESOURCE": "Mã/code đã tồn tại.",
  "VALIDATION_ERROR": "Dữ liệu request không hợp lệ.",
  "INVALID_STATE_TRANSITION": "Không thể chuyển trạng thái.",
  "SEAT_ALREADY_BOOKED": "Seat đã được người khác đặt.",
  "VEHICLE_SCHEDULE_CONFLICT": "Vehicle bị trùng lịch.",
  "MISSING_USER_HEADER": "Thiếu X-User-Id.",
  "INVALID_IDEMPOTENCY_KEY": "Idempotency key không hợp lệ hoặc payload khác.",
  "FORBIDDEN_RESOURCE": "User không sở hữu resource."
}
```

## 14. Ghi chú mapping snapshot

Tên enum và field trong request phải được đối chiếu lần cuối với entity/migration trước khi code. Nếu snapshot dùng tên cụ thể khác cho `route_stop`, `booking_item`, `vehicle_type` hoặc trạng thái, giữ tên database/entity làm canonical và cập nhật cả Markdown lẫn JSON catalog cùng lúc.
