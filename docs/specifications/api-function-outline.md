# Railway & Bus Booking System — API Function Outline

## 1. Mục tiêu

Tài liệu này là kế hoạch triển khai API dựa trên `db/snapshot2/db_snapshot2.1_forPostgres.sql`. Mục tiêu giai đoạn đầu là học chắc Spring Boot, REST, DTO, validation, JPA/Hibernate, transaction và quan hệ dữ liệu trước khi làm authentication, thanh toán thật hoặc hạ tầng phức tạp.

Nguyên tắc triển khai:

- PostgreSQL là nguồn dữ liệu chính cho nghiệp vụ booking.
- Controller chỉ nhận/trả HTTP và DTO; business rule nằm ở service.
- Không expose trực tiếp JPA entity ra API.
- Mọi endpoint collection có pagination, sorting và filtering khi phù hợp.
- Dùng UUID công khai nếu schema hỗ trợ; client không cần biết khóa nội bộ tuần tự.
- Không xóa dữ liệu nền tảng nếu dữ liệu đó đã được trip/booking tham chiếu.
- Chưa dùng authentication thật: tạm dùng header `X-User-Id`.

## 2. Thứ tự phụ thuộc

```text
Vehicle
  └─ Vehicle Section
       └─ Seat

Station
  └─ Route
       └─ Route Stop / Route Station

Vehicle + Route + Route Stop
  └─ Trip

Mock App User + Trip + Seat
  └─ Booking
       └─ Payment
            └─ Ticket
```

Station không có phụ thuộc kỹ thuật vào Vehicle. Tuy nhiên, đặt Station trong milestone nền tảng kế tiếp vẫn phù hợp cho cách học tuần tự.

## 3. Milestones

### M1 — Vehicle foundation

Resources: `vehicles`, `vehicle-sections`, `seats`.

Chức năng:

- CRUD vehicle.
- CRUD section thuộc vehicle.
- CRUD seat thuộc section.
- List theo quan hệ cha: sections của vehicle, seats của section.
- Filtering theo loại/phương tiện và trạng thái.
- Pagination, sorting.
- Validate tên/code/biển số hoặc mã phương tiện không trùng theo schema.
- Không xóa vehicle/section/seat đã được tham chiếu.

Kiến thức Spring cần nắm: `@RestController`, DTO, `@Valid`, `@Service`, `JpaRepository`, mapping quan hệ, `@Transactional`, `@ControllerAdvice`, `Pageable`.

### M2 — Station and route

Resources: `stations`, `routes`, `route-stops`.

Chức năng:

- CRUD station.
- CRUD route.
- Thêm, sửa, xóa route stop/route station.
- Giữ `stopOrder` duy nhất trong một route.
- Kiểm tra station đầu và cuối, thời gian dừng và thứ tự hợp lệ.
- List station theo route theo đúng thứ tự.
- Không xóa station đang được route/trip/booking tham chiếu.

Kiến thức Spring: nested resource, composite uniqueness, Specification/filter động, transaction cho cập nhật nhiều route stop.

### M3 — Trip

Resources: `trips`.

Chức năng:

- Tạo trip từ route và vehicle.
- Thiết lập departure/arrival time và trạng thái.
- Cập nhật trạng thái trip.
- Kiểm tra vehicle không bị trùng lịch.
- Tìm trip theo station đi, station đến, ngày đi, trạng thái.
- Không sửa route/vehicle nền của trip đã bắt đầu hoặc đã có booking, trừ endpoint nghiệp vụ riêng.

Kiến thức Spring: transaction boundary, date/time, dynamic query, optimistic locking nếu entity có version.

### M4 — Mock App User

Resources: `app-users`.

Chức năng:

- CRUD user giả lập.
- Dùng `X-User-Id` để xác định người gọi.
- Có thể dùng `X-Admin-User-Id` hoặc role mock cho endpoint quản trị nếu thật sự cần.
- Sau này thay mock resolver bằng Spring Security/Keycloak mà không đổi service contract.

### M5 — Booking

Resources: `bookings`, `booking-items` hoặc passenger/seat records tùy tên bảng trong snapshot.

Chức năng:

- Tạo booking cho một user và một trip.
- Chọn seat thuộc vehicle của trip.
- Lưu passenger information ở đúng bảng nghiệp vụ.
- Tính total amount ở service, không tin total từ client.
- Trạng thái ban đầu `PENDING`.
- Xem booking của user; xem chi tiết booking.
- Hủy booking theo rule trạng thái/thời gian.
- Chống trùng seat bằng transaction, constraint và cơ chế locking phù hợp.
- Hỗ trợ `X-Idempotency-Key` cho create booking.

Luồng chuẩn:

```text
POST booking → PENDING
      ↓
payment pending/success
      ↓
booking CONFIRMED
      ↓
ticket ISSUED
```

### M6 — Payment and ticket

Resources: `payments`, `tickets`.

Chức năng:

- Tạo payment cho booking.
- Mock success/failure.
- Không tạo payment cho booking đã hủy hoặc đã thanh toán.
- Payment success cập nhật booking thành `CONFIRMED` trong transaction.
- Tạo ticket sau payment success.
- Tra cứu ticket theo code và theo user.
- Refund/cancel chỉ triển khai nếu schema và business rule đã rõ.

## 4. Quy tắc HTTP chung

| Tình huống | Status |
|---|---:|
| Tạo thành công | 201 Created |
| Đọc/cập nhật thành công | 200 OK |
| Xóa thành công không trả body | 204 No Content |
| Request sai validation | 400 Bad Request |
| Thiếu/sai mock identity | 401 Unauthorized |
| Không có quyền | 403 Forbidden |
| Không tìm thấy | 404 Not Found |
| Xung đột trạng thái hoặc dữ liệu trùng | 409 Conflict |
| Lỗi không dự kiến | 500 Internal Server Error |

Error response nên thống nhất, ví dụ:

```json
{
  "timestamp": "2026-09-06T10:15:30Z",
  "status": 409,
  "code": "SEAT_ALREADY_BOOKED",
  "message": "The selected seat is no longer available.",
  "path": "/api/v1/bookings",
  "fieldErrors": []
}
```

## 5. Definition of Done cho từng resource

- Entity mapping đúng với snapshot.
- Request DTO và response DTO tách riêng.
- Validation ở boundary.
- Service có transaction phù hợp.
- Repository query không tạo N+1.
- Có unit test cho service và controller test cho happy/error path.
- Có migration/seed dữ liệu test nếu cần.
- Có pagination/filter/sort cho list API.
- Có tài liệu endpoint và JSON examples trong `api-specification.md` và `api-catalog.json`.

## 6. Không làm trong giai đoạn CRUD đầu

- Không thêm RabbitMQ chỉ để mở rộng kiến trúc.
- Không đưa Redis lock vào trước khi đo được vấn đề concurrency.
- Không tích hợp Keycloak/payment provider thật.
- Không tạo microservice.
- Không cam kết performance nếu chưa có benchmark.
