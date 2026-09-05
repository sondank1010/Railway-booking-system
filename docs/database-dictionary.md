# Data Dictionary - Phase 1

Tài liệu đặc tả cho 15 bảng lõi. Đây là thiết kế logic để vẽ ERD; chưa phải DDL cuối cùng.

## Quy ước chung

- Khóa chính dùng UUID.
- Các bảng có `created_at`, `updated_at` nếu dữ liệu có vòng đời thay đổi.
- Thời gian dùng `TIMESTAMPTZ`.
- Tiền dùng `NUMERIC(12,2)` và không dùng floating point.
- Trạng thái dùng enum hoặc `VARCHAR` + `CHECK`; khi vẽ ERD có thể ghi là enum.
- Không lưu trạng thái ghế còn/trống trong `seat_template` hoặc `vehicle`; trạng thái được suy ra từ `booking_item`.

## 1. `station`

**Mục đích:** Địa điểm dùng chung cho ga tàu, bến xe hoặc điểm trung chuyển.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `code` | VARCHAR(30) | Có | Mã duy nhất, ví dụ `HAN` |
| `name` | VARCHAR(150) | Có | Tên hiển thị |
| `station_type` | VARCHAR(20) | Có | `RAILWAY`, `BUS`, `MIXED` |
| `address` | VARCHAR(255) | Không | Địa chỉ |
| `city` | VARCHAR(100) | Có | Thành phố/tỉnh |
| `latitude` | NUMERIC(9,6) | Không | Tọa độ |
| `longitude` | NUMERIC(9,6) | Không | Tọa độ |
| `is_active` | BOOLEAN | Có | Mặc định `true` |
| `created_at` | TIMESTAMPTZ | Có | Thời điểm tạo |
| `updated_at` | TIMESTAMPTZ | Có | Thời điểm cập nhật |

Ràng buộc: unique `code`; index cho `code`, `city`, `is_active`.

## 2. `route`

**Mục đích:** Tuyến mẫu, chưa đại diện cho một lần chạy cụ thể.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `code` | VARCHAR(30) | Có | Mã tuyến duy nhất |
| `name` | VARCHAR(150) | Có | Tên tuyến |
| `transport_type` | VARCHAR(20) | Có | `RAILWAY`, `BUS` |
| `description` | TEXT | Không | Mô tả |
| `is_active` | BOOLEAN | Có | Có cho phép tạo chuyến mới không |
| `created_at` | TIMESTAMPTZ | Có |  |
| `updated_at` | TIMESTAMPTZ | Có |  |

Ràng buộc: unique `code`. Không lưu danh sách ga trong JSON hoặc text.

## 3. `route_stop`

**Mục đích:** Danh sách điểm dừng chuẩn và thứ tự của một tuyến.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `route_id` | UUID | Có | FK → `route.id` |
| `station_id` | UUID | Có | FK → `station.id` |
| `stop_sequence` | INTEGER | Có | Thứ tự tăng dần, bắt đầu từ 1 |
| `default_stop_minutes` | INTEGER | Không | Thời gian dừng mặc định |

Ràng buộc: unique (`route_id`, `stop_sequence`); thường unique (`route_id`, `station_id`); check `stop_sequence > 0`.

## 4. `vehicle`

**Mục đích:** Phương tiện vật lý có thể được phân công cho nhiều chuyến ở các thời điểm khác nhau.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `code` | VARCHAR(40) | Có | Mã xe/đoàn tàu duy nhất |
| `name` | VARCHAR(100) | Không | Tên hiển thị |
| `vehicle_type` | VARCHAR(20) | Có | `BUS`, `TRAIN` |
| `operator_name` | VARCHAR(150) | Không | Đơn vị vận hành |
| `status` | VARCHAR(20) | Có | `ACTIVE`, `MAINTENANCE`, `INACTIVE` |
| `created_at` | TIMESTAMPTZ | Có |  |
| `updated_at` | TIMESTAMPTZ | Có |  |

Ràng buộc: unique `code`.

## 5. `vehicle_section`

**Mục đích:** Phân khu vật lý của phương tiện: toa tàu, tầng xe, khoang.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `vehicle_id` | UUID | Có | FK → `vehicle.id` |
| `code` | VARCHAR(30) | Có | Ví dụ `COACH-01`, `FLOOR-1` |
| `name` | VARCHAR(100) | Có | Tên hiển thị |
| `section_type` | VARCHAR(20) | Có | `COACH`, `FLOOR`, `CABIN` |
| `display_order` | INTEGER | Có | Thứ tự hiển thị |

Ràng buộc: unique (`vehicle_id`, `code`).

## 6. `seat_template`

**Mục đích:** Sơ đồ ghế mẫu của một phân khu, không chứa trạng thái bán.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `section_id` | UUID | Có | FK → `vehicle_section.id` |
| `seat_label` | VARCHAR(20) | Có | Ví dụ `A01`, `12A` |
| `seat_class` | VARCHAR(20) | Có | `STANDARD`, `VIP`, `SLEEPER` |
| `seat_type` | VARCHAR(20) | Có | `SEAT`, `BED` |
| `row_number` | INTEGER | Không | Phục vụ hiển thị sơ đồ |
| `column_number` | INTEGER | Không | Phục vụ hiển thị sơ đồ |
| `is_active` | BOOLEAN | Có | Ghế có còn trong mẫu không |

Ràng buộc: unique (`section_id`, `seat_label`).

## 7. `trip`

**Mục đích:** Một lần chạy cụ thể của một tuyến bằng một phương tiện.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `trip_code` | VARCHAR(40) | Có | Mã chuyến hiển thị |
| `route_id` | UUID | Có | FK → `route.id` |
| `vehicle_id` | UUID | Có | FK → `vehicle.id` |
| `departure_at` | TIMESTAMPTZ | Có | Giờ khởi hành dự kiến |
| `arrival_at` | TIMESTAMPTZ | Không | Giờ đến dự kiến |
| `status` | VARCHAR(20) | Có | `SCHEDULED`, `BOARDING`, `DEPARTED`, `ARRIVED`, `CANCELLED` |
| `booking_open_at` | TIMESTAMPTZ | Không | Thời điểm mở bán |
| `booking_close_at` | TIMESTAMPTZ | Không | Thời điểm đóng bán |
| `created_at` | TIMESTAMPTZ | Có |  |
| `updated_at` | TIMESTAMPTZ | Có |  |

Ràng buộc: unique `trip_code`; check arrival sau departure; index (`route_id`, `departure_at`).

## 8. `trip_stop`

**Mục đích:** Bản chụp điểm dừng và lịch cụ thể của một chuyến, tách khỏi tuyến mẫu.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `trip_id` | UUID | Có | FK → `trip.id` |
| `station_id` | UUID | Có | FK → `station.id` |
| `stop_sequence` | INTEGER | Có | Thứ tự trên chuyến |
| `scheduled_arrival_at` | TIMESTAMPTZ | Không | Giờ đến dự kiến |
| `scheduled_departure_at` | TIMESTAMPTZ | Không | Giờ rời dự kiến |
| `actual_arrival_at` | TIMESTAMPTZ | Không | Giờ đến thực tế |
| `actual_departure_at` | TIMESTAMPTZ | Không | Giờ rời thực tế |

Ràng buộc: unique (`trip_id`, `stop_sequence`); check thứ tự thời gian hợp lệ; index (`station_id`, `scheduled_departure_at`).

## 9. `trip_seat`

**Mục đích:** Ghế cụ thể của một chuyến, được tạo từ `seat_template` khi mở chuyến.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `trip_id` | UUID | Có | FK → `trip.id` |
| `seat_template_id` | UUID | Không | FK nguồn để truy vết snapshot |
| `section_code` | VARCHAR(30) | Có | Snapshot tên phân khu |
| `seat_label` | VARCHAR(20) | Có | Snapshot nhãn ghế |
| `seat_class` | VARCHAR(20) | Có | Snapshot hạng ghế |
| `seat_type` | VARCHAR(20) | Có | `SEAT`, `BED` |
| `status` | VARCHAR(20) | Có | `ACTIVE`, `BLOCKED` |

Ràng buộc: unique (`trip_id`, `seat_label`). Không dùng `is_available`; availability đến từ `booking_item`.

## 10. `trip_fare`

**Mục đích:** Giá snapshot cho một cặp điểm lên/xuống trên một chuyến.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `trip_id` | UUID | Có | FK → `trip.id` |
| `origin_stop_id` | UUID | Có | FK → `trip_stop.id` |
| `destination_stop_id` | UUID | Có | FK → `trip_stop.id` |
| `seat_class` | VARCHAR(20) | Có | Hạng ghế áp dụng |
| `amount` | NUMERIC(12,2) | Có | Giá tiền |
| `currency` | CHAR(3) | Có | Ví dụ `VND` |

Ràng buộc: unique (`trip_id`, `origin_stop_id`, `destination_stop_id`, `seat_class`); origin sequence nhỏ hơn destination sequence; amount không âm.

## 11. `app_user`

**Mục đích:** Hồ sơ người dùng nghiệp vụ, chủ yếu là người đặt booking. Phân quyền admin/role để giai đoạn sau.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `external_subject` | VARCHAR(150) | Không | ID từ Keycloak sau này |
| `email` | VARCHAR(255) | Có | Unique |
| `full_name` | VARCHAR(150) | Có | Tên người đặt |
| `phone` | VARCHAR(30) | Không | Số điện thoại |
| `status` | VARCHAR(20) | Có | `ACTIVE`, `LOCKED`, `INACTIVE` |
| `created_at` | TIMESTAMPTZ | Có |  |
| `updated_at` | TIMESTAMPTZ | Có |  |

Ràng buộc: unique email; nếu dùng Keycloak thì unique `external_subject` khi có giá trị.

## 12. `booking`

**Mục đích:** Header của đơn đặt vé, chứa thông tin tổng quát và tổng tiền.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `booking_code` | VARCHAR(30) | Có | Mã đặt vé công khai, unique |
| `user_id` | UUID | Có | FK → `app_user.id` |
| `status` | VARCHAR(20) | Có | `PENDING`, `CONFIRMED`, `EXPIRED`, `CANCELLED` |
| `total_amount` | NUMERIC(12,2) | Có | Tổng tiền snapshot |
| `currency` | CHAR(3) | Có | `VND` |
| `expires_at` | TIMESTAMPTZ | Không | Hết hạn giữ chỗ |
| `confirmed_at` | TIMESTAMPTZ | Không | Thời điểm xác nhận |
| `created_at` | TIMESTAMPTZ | Có |  |
| `updated_at` | TIMESTAMPTZ | Có |  |

Ràng buộc: unique `booking_code`; total không âm; index (`user_id`, `created_at`) và (`status`, `expires_at`).

## 13. `booking_passenger`

**Mục đích:** Snapshot thông tin hành khách tại thời điểm đặt vé; không phụ thuộc việc người đó có tài khoản hay không.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `booking_id` | UUID | Có | FK → `booking.id` |
| `full_name` | VARCHAR(150) | Có | Tên trên vé |
| `identity_number` | VARCHAR(50) | Không | CCCD/hộ chiếu nếu cần |
| `passenger_type` | VARCHAR(20) | Có | `ADULT`, `CHILD`, `INFANT` |
| `phone` | VARCHAR(30) | Không | Liên hệ hành khách |
| `email` | VARCHAR(255) | Không | Email hành khách |
| `created_at` | TIMESTAMPTZ | Có |  |

## 14. `booking_item`

**Mục đích:** Dòng đặt vé quan trọng nhất: một hành khách giữ/mua một ghế trên một đoạn cụ thể của một chuyến.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `booking_id` | UUID | Có | FK → `booking.id` |
| `passenger_id` | UUID | Có | FK → `booking_passenger.id` |
| `trip_id` | UUID | Có | FK → `trip.id` |
| `trip_seat_id` | UUID | Có | FK → `trip_seat.id` |
| `origin_stop_id` | UUID | Có | FK → `trip_stop.id` |
| `destination_stop_id` | UUID | Có | FK → `trip_stop.id` |
| `origin_sequence` | INTEGER | Có | Snapshot thứ tự điểm lên |
| `destination_sequence` | INTEGER | Có | Snapshot thứ tự điểm xuống |
| `seat_label` | VARCHAR(20) | Có | Snapshot để in vé |
| `price_amount` | NUMERIC(12,2) | Có | Giá tại lúc đặt |
| `currency` | CHAR(3) | Có | `VND` |
| `status` | VARCHAR(20) | Có | `HELD`, `CONFIRMED`, `RELEASED` |
| `held_until` | TIMESTAMPTZ | Không | Hạn giữ ghế |
| `created_at` | TIMESTAMPTZ | Có |  |
| `updated_at` | TIMESTAMPTZ | Có |  |

Ràng buộc: origin sequence < destination sequence; các `HELD`/`CONFIRMED` của cùng `trip_seat` không được chồng đoạn; index (`trip_id`, `trip_seat_id`) và GiST phục vụ kiểm tra overlap.

## 15. `payment`

**Mục đích:** Lưu từng lần thử thanh toán cho booking; không phải hóa đơn.

| Cột | Kiểu | Bắt buộc | Ghi chú |
|---|---|---:|---|
| `id` | UUID | Có | PK |
| `booking_id` | UUID | Có | FK → `booking.id` |
| `provider` | VARCHAR(30) | Có | Ví dụ `STRIPE` |
| `provider_payment_id` | VARCHAR(150) | Không | ID payment intent/charge |
| `idempotency_key` | VARCHAR(150) | Có | Chống tạo thanh toán trùng |
| `amount` | NUMERIC(12,2) | Có | Số tiền lần thanh toán |
| `currency` | CHAR(3) | Có | `VND` hoặc currency provider hỗ trợ |
| `status` | VARCHAR(20) | Có | `PENDING`, `SUCCEEDED`, `FAILED`, `REFUNDED` |
| `failure_reason` | TEXT | Không | Lý do thất bại |
| `paid_at` | TIMESTAMPTZ | Không | Thời điểm thành công |
| `created_at` | TIMESTAMPTZ | Có |  |
| `updated_at` | TIMESTAMPTZ | Có |  |

Ràng buộc: unique (`provider`, `provider_payment_id`) khi provider ID khác null; unique (`booking_id`, `idempotency_key`); amount không âm.

## Quan hệ tổng thể để vẽ ERD

```text
station ──< route_stop >── route ──< trip >── vehicle
                                      │          │
                                      │          └──< vehicle_section ──< seat_template
                                      │
                                      ├──< trip_stop
                                      ├──< trip_seat ──< booking_item
                                      └──< trip_fare

app_user ──< booking ──< booking_passenger
                 │
                 ├──< booking_item
                 └──< payment
```

Lưu ý khi vẽ: `booking_item` tham chiếu đồng thời `trip`, `trip_seat`, hai `trip_stop` và một `booking_passenger`. Đây là bảng giữ logic chống bán trùng ghế theo đoạn.

## Index theo từng bảng và quan hệ FK


### A. Index của từng bảng

PK và UNIQUE đã tự tạo index. Các index/unique quan trọng còn lại:

| # | Bảng | Index/constraint | Mục đích |
|---:|---|---|---|
| 1 | station | `(is_active, name)`; `UNIQUE(code)` | Liệt kê ga đang hoạt động; tra cứu theo mã. |
| 2 | route | `(is_active, name)`; `UNIQUE(code)` | Tìm tuyến đang hoạt động; tra cứu theo mã. |
| 3 | route_stop | `UNIQUE(route_id, stop_sequence)`; `UNIQUE(route_id, station_id)`; `(route_id, stop_sequence)` | Bảo đảm thứ tự/ga không trùng; tải điểm dừng đúng thứ tự. |
| 4 | vehicle | `(is_active, vehicle_type)`; `UNIQUE(code)` | Lọc phương tiện theo loại/trạng thái; tra cứu mã. |
| 5 | vehicle_section | `UNIQUE(vehicle_id, section_code)`; `(vehicle_id, section_sequence)` | Mã section duy nhất trong xe; hiển thị theo thứ tự. |
| 6 | seat_template | `UNIQUE(vehicle_section_id, seat_code)`; `(vehicle_section_id, is_active)` | Mã ghế duy nhất trong section; lấy ghế mẫu đang dùng. |
| 7 | trip | `(route_id, departure_at, status)`; `(vehicle_id, departure_at)`; `(status, departure_at)` | Tìm chuyến; kiểm tra xe trùng lịch; lấy chuyến theo trạng thái. |
| 8 | trip_stop | `UNIQUE(trip_id, stop_sequence)`; `(station_id, scheduled_arrival_at)`; `(trip_id, stop_sequence)` | Thứ tự dừng duy nhất; tìm chuyến ghé ga; tải timeline. |
| 9 | trip_seat | `UNIQUE(trip_id, seat_template_id)`; `(trip_id, vehicle_section_id)` | Mỗi ghế mẫu chỉ sinh một ghế/chuyến; sơ đồ ghế theo section. |
| 10 | trip_fare | `UNIQUE(trip_id, origin_sequence, destination_sequence, vehicle_section_id, fare_type)`; `(trip_id, origin_sequence, destination_sequence)` | Không trùng giá cùng chặng; tra giá theo ga đi/đến. |
| 11 | app_user | `UNIQUE(email)`; `(phone)` nếu cần | Đăng nhập/tìm user; tra cứu theo điện thoại. |
| 12 | booking | `UNIQUE(booking_code)`; `(app_user_id, created_at DESC)`; `(status, expires_at)` | Tra booking; lịch sử user; tìm giữ chỗ hết hạn. |
| 13 | booking_passenger | `(booking_id)`; `(document_type, document_number)` | Lấy hành khách; tra cứu/xác thực giấy tờ. |
| 14 | booking_item | `(booking_id)`; `(trip_id, origin_sequence, destination_sequence, status)`; `(trip_seat_id, status)` | Lấy vé; kiểm tra xung đột chặng; lịch sử ghế. |
| 15 | payment | `UNIQUE(provider, provider_payment_id)`; `(booking_id, created_at DESC)`; `(status, created_at)` | Idempotency webhook; lịch sử payment; đối soát/retry. |

Không dùng `UNIQUE(trip_id, trip_seat_id)` cho `booking_item`: cùng một ghế được bán cho nhiều đoạn không chồng lấp. Sau này có thể thêm PostgreSQL exclusion constraint trên khoảng sequence.

### B. Quan hệ FK và cardinality

`1:N` nghĩa là một bản ghi cha có nhiều bản ghi con; `N:1` là chiều ngược lại; `N:N` phải triển khai qua bảng trung gian.

| FK (bảng con → bảng cha) | Quan hệ | Ý nghĩa |
|---|---:|---|
| route_stop.route_id → route.id | 1:N | Một route có nhiều route_stop. |
| route_stop.station_id → station.id | N:1 | Một station có thể ở nhiều route_stop. |
| vehicle_section.vehicle_id → vehicle.id | 1:N | Một vehicle có nhiều section. |
| seat_template.vehicle_section_id → vehicle_section.id | 1:N | Một section có nhiều ghế mẫu. |
| trip.route_id → route.id | 1:N | Một route có nhiều trip theo ngày/giờ. |
| trip.vehicle_id → vehicle.id | 1:N | Một vehicle phục vụ nhiều trip theo thời gian. |
| trip_stop.trip_id → trip.id | 1:N | Một trip có nhiều trip_stop. |
| trip_stop.route_stop_id → route_stop.id | N:1 | trip_stop là snapshot của route_stop. |
| trip_stop.station_id → station.id | N:1 | Một station được ghé trong nhiều trip_stop. |
| trip_seat.trip_id → trip.id | 1:N | Một trip có nhiều ghế bán được. |
| trip_seat.seat_template_id → seat_template.id | N:1 | Mỗi ghế chuyến bắt nguồn từ một ghế mẫu. |
| trip_seat.vehicle_section_id → vehicle_section.id | N:1 | Ghế chuyến thuộc một section. |
| trip_fare.trip_id → trip.id | 1:N | Một trip có nhiều mức giá. |
| trip_fare.vehicle_section_id → vehicle_section.id | N:1 | Giá áp dụng cho một section hoặc NULL (giá chung). |
| booking.app_user_id → app_user.id | 1:N | Một user tạo nhiều booking. |
| booking_passenger.booking_id → booking.id | 1:N | Một booking có nhiều hành khách. |
| booking_item.booking_id → booking.id | 1:N | Một booking có nhiều vé/chặng. |
| booking_item.trip_id → trip.id | N:1 | Nhiều item thuộc một trip. |
| booking_item.trip_seat_id → trip_seat.id | N:1 | Một ghế có thể ở nhiều item nếu đoạn không chồng lấp. |
| booking_item.passenger_id → booking_passenger.id | N:1 | Một passenger có thể có nhiều item. |
| payment.booking_id → booking.id | 1:N | Một booking có nhiều payment attempt. |

### C. Quan hệ N:N và 1:1

- `route` ↔ `station`: N:N qua `route_stop`.
- `trip` ↔ `seat_template`: N:N về nghiệp vụ qua `trip_seat`.
- `booking` ↔ `trip_seat`: N:N theo chặng qua `booking_item`.
- Phase 1 chưa có quan hệ 1:1 bắt buộc. `trip_seat` không 1:1 với `seat_template` trên toàn hệ thống vì một ghế mẫu được tái sử dụng trên nhiều trip.

