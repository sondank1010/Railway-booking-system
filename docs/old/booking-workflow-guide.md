# Booking Workflow Guide — Schema 2.1 First

## 1. Nguồn sự thật

Khi thiết kế và triển khai booking, dùng thứ tự ưu tiên sau:

1. `db/snapshot2/db_snapshot2.1_forPostgres.sql` là nguồn sự thật chính.
2. Entity và source code hiện tại là nguồn thứ hai.
3. `docs/specifications/api-specification.md` chỉ dùng để tham khảo danh sách endpoint.
4. Không lấy request/response body mẫu trong API specification làm contract chính thức.

Response DTO sẽ được thiết kế riêng khi triển khai từng endpoint, dựa trên schema, source code và nhu cầu thực tế của frontend.

## 2. Domain booking theo schema 2.1

```text
AppUser
   └── Booking
         ├── BookingPassenger
         ├── Ticket
         └── Payment

Trip
   ├── TripStop
   ├── TripSeat
   └── TripFare

Ticket
   ├── Booking
   ├── BookingPassenger
   ├── Trip
   ├── TripSeat
   ├── Origin TripStop
   └── Destination TripStop
```

Trong schema hiện tại, `Ticket` vừa là dòng ghế/chặng của booking, vừa trở thành vé sau khi được xác nhận. Không tạo thêm `BookingItem` nếu vẫn giữ schema 2.1.

### State flow

| Sự kiện | Booking | Ticket | Payment |
|---|---|---|---|
| Tạo booking | `PENDING` | `HELD` | Chưa có |
| Tạo payment | `PENDING` | `HELD` | `PENDING` |
| Thanh toán thành công | `CONFIRMED` | `CONFIRMED` | `SUCCEEDED` |
| Hủy trước thanh toán | `CANCELLED` | `RELEASED` | Chưa có hoặc `FAILED` |
| Hết hạn | `EXPIRED` | `RELEASED` | `FAILED` hoặc chưa có |

## 3. Temporary current user trước khi có auth

Schema bắt buộc `booking.user_id` tham chiếu đến `app_user.id`. Trong khi chưa có Spring Security/JWT, backend chưa thể tự xác định người đang gửi request.

Quy ước tạm thời:

```http
X-User-Id: <UUID của app_user.id>
```

`X-User-Id` chỉ là HTTP header phục vụ development:

- Không phải field của `AppUser`.
- Không phải JWT hay cơ chế đăng nhập.
- Không chứng minh danh tính thật của người gửi.
- Không được dùng như giải pháp security production.
- Không đặt `userId` trong booking request body.

Luồng tạm thời:

```text
X-User-Id
    ↓
Tìm AppUser theo app_user.id
    ↓
Yêu cầu status = ACTIVE
    ↓
Gán AppUser vào Booking.user
```

Các thao tác cần current user:

- Tạo booking.
- Xem booking của tôi.
- Xem chi tiết booking có kiểm tra ownership.
- Hủy booking.
- Tạo/xem payment của booking.
- Xem ticket của tôi.

Các thao tác tìm trip, xem stop, xem ghế và xem giá không cần current user.

Sau khi có auth:

```text
Authorization: Bearer <JWT>
        ↓
Spring Security xác thực token
        ↓
JWT claim sub
        ↓
AppUser.externalSubject
        ↓
AppUser.id
        ↓
BookingService
```

`AppUser.id` là ID nội bộ PostgreSQL. `AppUser.externalSubject` là ID ổn định đến từ identity provider sau này.

## 4. Phần A — Mock current user

Mục tiêu của phần A là cung cấp actor cho booking logic, chưa triển khai authentication.

Các bước:

1. Dùng AppUser CRUD hiện tại để tạo user test.
2. Quy ước endpoint cần identity nhận header `X-User-Id`.
3. Controller đọc UUID từ header, tách biệt với request body.
4. Service tìm `AppUser` bằng UUID đó.
5. Service từ chối user không tồn tại hoặc không có trạng thái `ACTIVE`.
6. Khi tạo booking, gán user đã resolve vào `Booking.user`.
7. Khi đọc/hủy/thanh toán, kiểm tra `booking.user.id` trùng actor user ID.
8. Ghi rõ trong tài liệu rằng header này chỉ dùng cho development và sẽ được thay bằng Spring Security/JWT.

Không cần tạo field `xUserId` trong entity hoặc bảng `app_user`.

## 5. Phần B — Seat availability theo chặng

Đầu vào nghiệp vụ:

```text
tripId
originStopId
destinationStopId
```

Flow:

1. Trip tồn tại và có trạng thái cho phép booking.
2. Origin và destination đều là `TripStop` của trip đó.
3. `origin.stopSequence < destination.stopSequence`.
4. Chỉ xét `TripSeat` có trạng thái `ACTIVE`.
5. Loại ghế có ticket `HELD` hoặc `CONFIRMED` chồng đoạn.
6. Lấy `seatClass` qua `TripSeat → SeatTemplate`.
7. Tìm `TripFare` theo trip, origin, destination và seat class.

Không chuyển `TripSeat.status` thành `BOOKED`. Availability được suy ra từ ticket theo trip, seat và đoạn hành trình.

## 6. Phần C — Create booking

Một request nghiệp vụ cần đủ dữ liệu để tạo:

- Một `Booking`.
- Một hoặc nhiều `BookingPassenger`.
- Một `Ticket` cho mỗi ghế/hành khách.

Flow:

1. Resolve actor từ `X-User-Id`.
2. Kiểm tra user `ACTIVE`.
3. Kiểm tra trip và booking window.
4. Kiểm tra origin/destination và thứ tự stop.
5. Kiểm tra tất cả `TripSeat` thuộc trip và đang `ACTIVE`.
6. Không cho chọn trùng cùng một `TripSeat` trong request.
7. Kiểm tra thông tin hành khách.
8. Lấy `seatClass` từ `SeatTemplate`.
9. Tìm `TripFare` và lấy amount từ server.
10. Tính `Booking.totalAmount` bằng tổng fare của các ticket.
11. Tạo `Booking(PENDING)`.
12. Tạo `BookingPassenger`.
13. Tạo `Ticket(HELD)` và lưu snapshot stop sequence, seat label, price.
14. Lưu toàn bộ trong một transaction.

Schema cho phép `trip_seat.seat_template_id` là null, nhưng pricing hiện cần `SeatTemplate.seatClass`. Trong flow ban đầu, chỉ cho booking ghế có `SeatTemplate` hợp lệ. Nếu cần hỗ trợ ghế không còn template, schema nên có thêm snapshot `seat_class` trong `trip_seat`.

## 7. Phần D — Booking detail và history

Endpoint tham khảo:

```text
GET /bookings/{bookingId}
GET /bookings/me
```

Business rules:

- Booking phải tồn tại.
- User chỉ được xem booking của mình.
- Detail lấy booking, passengers và tickets.
- History có filter theo `BookingStatus`.
- Có pagination và sorting hợp lệ.
- Query cần tránh N+1.

Response body được thiết kế khi triển khai endpoint, không sao chép API example.

## 8. Phần E — Cancel booking

Endpoint tham khảo:

```text
POST /bookings/{bookingId}/cancel
```

Flow ban đầu:

```text
Booking PENDING → CANCELLED
Ticket HELD     → RELEASED
```

Business rules:

- Booking thuộc actor user.
- Chỉ hủy booking `PENDING` trong phase đầu.
- Booking `CONFIRMED` liên quan refund nên xử lý sau.
- Booking `CANCELLED` hoặc `EXPIRED` không chuyển trạng thái lại.
- Cập nhật booking và toàn bộ ticket trong một transaction.

## 9. Phần F — Payment thông thường

Schema payment yêu cầu:

```text
booking_id
provider
idempotency_key
amount
status
created_at
```

Tạo payment:

1. Booking thuộc actor user.
2. Booking đang `PENDING`.
3. Amount lấy từ `Booking.totalAmount`.
4. Không tin amount do client cung cấp.
5. Tạo `Payment(PENDING)`.

Mock payment success trong một transaction:

```text
Payment PENDING → SUCCEEDED
Booking PENDING → CONFIRMED
Ticket HELD     → CONFIRMED
```

`payment.idempotency_key` khác hoàn toàn `X-User-Id`:

- `X-User-Id` xác định actor.
- `idempotency_key` chống tạo/trừ tiền lặp khi payment request được retry.

Booking schema không có idempotency key, vì vậy không triển khai booking idempotency chỉ vì API outline có nhắc tới.

## 10. Phần G — Ticket API

Theo schema hiện tại:

- Ticket được tạo lúc booking với trạng thái `HELD`.
- Payment thành công chuyển nó thành `CONFIRMED`.
- Cancel/expire chuyển nó thành `RELEASED`.

Endpoint khả thi với schema hiện tại:

```text
GET /tickets/{ticketId}
GET /tickets/me
```

Schema không có `ticket_code`, nên chưa thể triển khai đúng `GET /tickets/by-code/{ticketCode}` nếu không thay đổi schema.

## 11. Phần H — Expiration

Schema có `booking.expires_at` và `ticket.held_until`.

Flow cần có sau này:

```text
Booking PENDING quá hạn → EXPIRED
Ticket HELD             → RELEASED
```

Ticket quá hạn nhưng vẫn còn trạng thái `HELD` tiếp tục chặn ghế. Do đó scheduler hoặc một cơ chế cleanup là bắt buộc trước khi hoàn thiện production workflow.

## 12. Concurrency sau normal booking

Schema 2.1 đã có PostgreSQL exclusion constraint:

```text
ex_ticket_no_overlapping_active_segments
```

Constraint ngăn cùng một `TripSeat` có hai ticket `HELD/CONFIRMED` chồng đoạn. Giữ nguyên constraint khi viết logic thường.

Đến phase concurrency mới thực hiện:

1. Viết concurrent request test.
2. Quan sát database constraint bảo vệ invariant.
3. Map constraint violation thành conflict nghiệp vụ.
4. Đánh giá atomic SQL/locking nếu constraint chưa đủ.
5. Chỉ dùng pessimistic locking khi có lý do cụ thể.

## 13. Thứ tự triển khai

1. Phần A — Mock current user.
2. Phần B — Seat availability theo chặng.
3. Phần C — Create booking transaction.
4. Phần D — Booking detail/history.
5. Phần E — Cancellation.
6. Phần F — Payment.
7. Phần G — Ticket queries.
8. Phần H — Expiration.
9. Concurrency correctness.
10. Queue/Waiting Room.
11. Rate limiting.

