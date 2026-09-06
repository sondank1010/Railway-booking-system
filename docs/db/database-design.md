# Database Design - Phase 1

Tài liệu này mô tả hướng thiết kế cơ sở dữ liệu cho Railway + Bus Booking System ở phase đầu tiên.

Mục tiêu của phase này không phải là tạo thật nhiều bảng, mà là tạo đúng nền móng cho các workflow quan trọng:

- Quản lý ga/bến, tuyến đường, điểm dừng.
- Quản lý phương tiện, khoang/toa, ghế.
- Tạo chuyến chạy cụ thể theo ngày giờ.
- Tìm chuyến theo điểm đi, điểm đến, thời gian.
- Giữ chỗ và đặt vé có kiểm soát.
- Thanh toán và đối soát trạng thái booking.
- Chuẩn bị trước cho concurrency, pricing, audit, notification mà chưa làm hệ thống quá phức tạp.

## 1. Nguyên tắc thiết kế

### PostgreSQL là source of truth

Tất cả dữ liệu giao dịch quan trọng như chuyến, ghế, booking, payment phải nằm trong PostgreSQL.

Redis nếu dùng sau này chỉ nên phục vụ cache, rate limit, hoặc dữ liệu tạm ngắn hạn. Redis không nên là nơi quyết định cuối cùng ghế nào đã bán.

### Tách dữ liệu mẫu và dữ liệu vận hành

Một lỗi thiết kế hay gặp là trộn "tuyến mẫu" với "chuyến chạy thật".

Ví dụ:

- Tuyến Hà Nội -> Đà Nẵng là dữ liệu mẫu.
- Chuyến tàu SE1 ngày 2026-09-10 lúc 20:00 là dữ liệu vận hành.

Vì vậy database cần tách:

- `route`, `route_stop`: mô tả tuyến và thứ tự điểm dừng.
- `trip`, `trip_stop`: mô tả một chuyến cụ thể, có ngày giờ cụ thể.

### Không lưu trạng thái ghế rỗng trên bảng ghế gốc

Ghế gốc chỉ mô tả sơ đồ ghế của phương tiện.

Ghế còn hay hết phụ thuộc vào:

- chuyến nào,
- đoạn nào,
- booking nào đang giữ hoặc đã xác nhận.

Do đó không nên có kiểu `seat.is_available`. Availability nên được tính từ booking/booking item.

### Thiết kế segment-aware

Với tàu hoặc xe chạy qua nhiều điểm dừng, cùng một ghế có thể bán cho nhiều khách nếu các đoạn đi không bị chồng nhau.

Ví dụ tuyến:

```text
A -> B -> C -> D
```

Cùng ghế `A1` có thể bán cho:

- khách 1: A -> B
- khách 2: B -> D

Nhưng không thể bán đồng thời:

- khách 1: A -> C
- khách 2: B -> D

Vì hai đoạn này chồng nhau ở đoạn B -> C.

Đây là điểm quan trọng nhất trong database booking. Nếu chỉ đặt unique `(trip_id, seat_id)`, hệ thống sẽ biến mỗi ghế thành "chỉ bán một lần cho cả chuyến", không phù hợp với railway/bus nhiều điểm dừng.

## 2. Nhóm bảng Master Data

Nhóm này mô tả những dữ liệu nền tương đối ổn định.

### `station`

Lưu ga tàu, bến xe, hoặc điểm dừng hỗn hợp.

Phục vụ:

- tìm chuyến theo điểm đi/điểm đến,
- tạo route,
- hiển thị lịch trình,
- quản trị dữ liệu vận tải.

Các thông tin nên có:

- mã station duy nhất,
- tên,
- loại điểm dừng: ga tàu, bến xe, hoặc mixed,
- địa chỉ/thành phố,
- trạng thái hoạt động.

Vì sao cần bảng riêng:

Nếu lưu trực tiếp tên ga trong route/trip, sau này đổi tên hoặc chuẩn hóa dữ liệu sẽ rất khó. Station là thực thể được dùng lại nhiều lần.

### `route`

Mô tả một tuyến mẫu.

Ví dụ:

- Hà Nội -> Đà Nẵng,
- Sài Gòn -> Nha Trang,
- Bus Hà Nội -> Hải Phòng.

Phục vụ:

- quản lý tuyến,
- tạo chuyến định kỳ,
- tìm kiếm chuyến,
- thống kê theo tuyến.

Route không nên chứa toàn bộ danh sách điểm dừng dưới dạng text hoặc JSON, vì ta cần query theo từng điểm dừng.

### `route_stop`

Mô tả các điểm dừng của một route theo thứ tự.

Ví dụ:

```text
Route SE1:
1. Hà Nội
2. Vinh
3. Huế
4. Đà Nẵng
```

Phục vụ:

- xác định một station có nằm trên route hay không,
- biết thứ tự điểm đi trước điểm đến,
- hỗ trợ tìm chuyến từ origin đến destination,
- làm template để sinh `trip_stop`.

Vì sao cần `stop_sequence`:

Booking chỉ hợp lệ nếu origin có sequence nhỏ hơn destination. Đây là nền tảng để kiểm tra đoạn đi có hợp lệ hay không.

## 3. Nhóm bảng Vehicle & Seating

Nhóm này mô tả phương tiện và sơ đồ ghế gốc.

### `vehicle`

Lưu phương tiện vận hành.

Ví dụ:

- tàu SE1,
- xe bus 45 chỗ biển số X,
- tàu có nhiều toa.

Phục vụ:

- gán phương tiện cho trip,
- quản lý trạng thái bảo trì/hoạt động,
- phân biệt bus/train.

Không nên tách ngay thành nhiều bảng kế thừa phức tạp như `bus_vehicle`, `train_vehicle` nếu phase đầu chưa cần. Một bảng `vehicle` có trường `vehicle_type` là đủ cho monolith giai đoạn đầu.

### `vehicle_section`

Mô tả toa/khoang/tầng/khu vực ghế trong phương tiện.

Ví dụ:

- Train: Coach A, Coach B.
- Bus: Floor 1, Cabin thường.

Phục vụ:

- nhóm ghế theo toa/khoang,
- hỗ trợ sơ đồ ghế,
- mở rộng cho train nhiều toa mà không phá schema.

Vì sao không để tất cả ghế trực tiếp dưới `vehicle`:

Bus đơn giản có thể chỉ có một section mặc định. Nhưng train thường có nhiều toa, mỗi toa có sơ đồ và hạng ghế khác nhau. `vehicle_section` giúp một mô hình dùng được cho cả bus và railway.

### `seat_template`

Mô tả ghế gốc của phương tiện.

Ví dụ:

- A1, A2, B1,
- Coach 1 - Seat 12,
- Sleeper cabin 2 - bed 4.

Phục vụ:

- quản lý layout ghế,
- tạo snapshot ghế cho từng trip,
- phân loại hạng ghế,
- hiển thị seat map.

Vì sao gọi là template:

Ghế trên phương tiện là cấu hình gốc. Khi tạo một trip, hệ thống nên tạo ra danh sách ghế cụ thể cho trip đó ở bảng `trip_seat`. Nhờ vậy nếu sau này phương tiện đổi layout, các trip cũ vẫn giữ đúng dữ liệu lịch sử.

## 4. Nhóm bảng Trip & Schedule

Nhóm này mô tả chuyến chạy cụ thể.

### `trip`

Lưu một chuyến vận hành cụ thể.

Ví dụ:

- Route Hà Nội -> Đà Nẵng,
- vehicle SE1,
- departure 2026-09-10 20:00.

Phục vụ:

- tìm kiếm chuyến,
- booking,
- lifecycle chuyến: scheduled, boarding, departed, completed, cancelled,
- load testing endpoint search và booking.

`trip` nên tham chiếu tới:

- `route`,
- `vehicle`,
- thời gian khởi hành/kết thúc dự kiến,
- trạng thái chuyến.

Vì sao không booking trực tiếp vào route:

Route chỉ là tuyến mẫu. Người dùng đặt chỗ trên một chuyến cụ thể theo ngày giờ cụ thể, không đặt vào route chung.

### `trip_stop`

Lưu các điểm dừng cụ thể của một trip.

Nó thường được sinh từ `route_stop`, nhưng có thêm thời gian thực tế/dự kiến cho chuyến đó.

Phục vụ:

- tìm chuyến theo origin/destination,
- hiển thị lịch trình chính xác,
- tính đoạn đi,
- kiểm tra booking từ điểm nào đến điểm nào,
- hỗ trợ delay/cập nhật giờ chạy sau này.

Vì sao cần cả `route_stop` và `trip_stop`:

`route_stop` là kế hoạch tuyến mẫu. `trip_stop` là lịch cụ thể của chuyến. Một trip có thể delay, bỏ điểm dừng, hoặc điều chỉnh giờ mà không làm thay đổi route gốc.

### `trip_seat`

Lưu ghế cụ thể của một trip.

Phục vụ:

- booking ghế theo trip,
- snapshot seat label/class/section tại thời điểm trip được tạo,
- tránh phụ thuộc quá chặt vào layout phương tiện hiện tại.

Vì sao không booking trực tiếp vào `seat_template`:

Nếu phương tiện đổi layout, các booking cũ có thể bị sai nghĩa. `trip_seat` giúp booking luôn gắn với snapshot của chuyến cụ thể.

## 5. Nhóm bảng User & Booking

Nhóm này là lõi nghiệp vụ đặt vé.

### `app_user`

Lưu người dùng trong hệ thống.

Phục vụ:

- quản lý chủ booking,
- xem lịch sử đặt vé,
- phân quyền cơ bản ở phase đầu,
- mapping với Keycloak/Supabase Auth sau này nếu cần.

Không nên đặt tên bảng là `user` vì `user` dễ va với keyword/hàm hệ thống trong database.

Ở phase đầu, `app_user` có thể lưu email, phone, full name, status. Khi tích hợp auth ngoài, có thể thêm `external_subject`.

### `booking`

Lưu đơn đặt chỗ tổng.

Một booking đại diện cho một giao dịch đặt vé của user.

Phục vụ:

- giữ trạng thái tổng: pending payment, confirmed, expired, cancelled,
- tính tổng tiền,
- quản lý thời hạn giữ chỗ,
- liên kết payment,
- hiển thị lịch sử đơn.

Booking không nên đại diện cho từng ghế riêng lẻ. Một booking có thể có nhiều passenger và nhiều booking item.

### `booking_passenger`

Lưu thông tin hành khách tại thời điểm đặt vé.

Phục vụ:

- đặt vé cho người khác,
- giữ snapshot tên/giấy tờ/độ tuổi,
- tránh booking cũ bị thay đổi nếu user sửa profile.

Vì sao không chỉ dùng `app_user`:

Người mua vé không nhất thiết là người đi. Một user có thể đặt vé cho gia đình hoặc bạn bè.

### `booking_item`

Lưu từng ghế/đoạn đi được đặt trong booking.

Đây là bảng rất quan trọng.

Mỗi dòng nên đại diện cho:

- một passenger,
- một trip,
- một trip seat,
- một origin trip stop,
- một destination trip stop,
- một giá vé snapshot,
- một trạng thái giữ chỗ/xác nhận.

Phục vụ:

- kiểm tra seat availability,
- chống double booking,
- hỗ trợ nhiều hành khách trong một booking,
- hỗ trợ cùng một ghế được bán cho các đoạn không chồng nhau,
- tính doanh thu theo chặng.

Vì sao cần `origin_sequence` và `destination_sequence`:

PostgreSQL có thể dùng range constraint để ngăn hai booking active chồng đoạn trên cùng một ghế. Ví dụ lưu đoạn đi là `[origin_sequence, destination_sequence)`.

Trạng thái item nên tách với trạng thái booking:

- Booking có thể là `PENDING_PAYMENT`.
- Item bên trong có thể là `HELD`.
- Khi thanh toán thành công, item chuyển thành `CONFIRMED`.
- Khi quá hạn thanh toán, item chuyển thành `RELEASED`.

Tách như vậy giúp workflow rõ hơn và dễ xử lý expiry.

## 6. Nhóm bảng Payment

### `payment`

Lưu thông tin thanh toán cho booking.

Phục vụ:

- tạo payment attempt,
- lưu provider như Stripe hoặc mock payment,
- nhận webhook,
- đối soát trạng thái,
- retry thanh toán,
- refund sau này.

Payment nên tách khỏi booking vì một booking có thể có nhiều lần thử thanh toán.

Ví dụ:

- lần 1 failed,
- lần 2 success.

Booking chỉ cần biết trạng thái tổng hiện tại. Chi tiết từng lần thanh toán nằm trong `payment`.

Payment cũng nên có idempotency/provider reference để tránh xử lý webhook trùng.

## 7. Bảng Pricing

### `trip_fare`

Phase đầu có thể thêm bảng này nếu muốn booking thực tế hơn.

`trip_fare` lưu giá cho một đoạn đi cụ thể trong một trip.

Ví dụ:

- Hà Nội -> Vinh, ghế thường: 250.000 VND
- Hà Nội -> Đà Nẵng, giường nằm: 850.000 VND

Phục vụ:

- tính giá theo origin/destination,
- tính giá theo hạng ghế,
- snapshot giá vào `booking_item`,
- chuẩn bị cho pricing rule sau này.

Nếu muốn phase đầu thật gọn, có thể tạm dùng `trip.base_price`. Nhưng với railway/bus nhiều điểm dừng, `trip_fare` hợp lý hơn vì giá thường phụ thuộc vào chặng.

Khuyến nghị: đưa `trip_fare` vào phase 1 nhưng giữ đơn giản, chưa cần dynamic pricing.

## 8. Các bảng chưa nên làm ngay

### `notification`

Nên để phase sau.

Lý do:

- chưa cần cho booking core,
- có thể phát sinh nhiều loại payload,
- có thể dùng PostgreSQL JSONB khi làm.

### `audit_log`

Nên để phase sau hoặc chỉ thêm khi bắt đầu admin workflow.

Lý do:

- hữu ích cho portfolio,
- nhưng chưa cần để chứng minh booking core,
- có thể thiết kế bằng PostgreSQL JSONB trước khi nghĩ tới MongoDB.

### `refund`

Nên để sau payment success.

Lý do:

- refund phụ thuộc policy hủy vé,
- nếu làm quá sớm sẽ kéo thêm nhiều trạng thái nghiệp vụ.

### `ticket`

Có thể sinh sau khi booking confirmed.

Phase đầu chưa cần bảng riêng nếu booking item đã chứa đủ thông tin vé. Khi cần QR code, ticket number, boarding validation thì thêm `ticket`.

### `pricing_rule`

Để sau.

Phase đầu nên dùng `trip_fare` cố định. Dynamic pricing/rule engine là một tầng phức tạp khác.

## 9. Luồng nghiệp vụ được schema hỗ trợ

### Tìm chuyến

Input:

- origin station,
- destination station,
- ngày đi,
- loại phương tiện nếu có.

Database query:

- tìm route/trip có cả origin và destination trong `trip_stop`,
- kiểm tra `origin.sequence < destination.sequence`,
- lọc `trip.departure_at`,
- trả về trip phù hợp.

Bảng liên quan:

- `station`,
- `route`,
- `route_stop`,
- `trip`,
- `trip_stop`.

### Xem ghế còn trống

Input:

- trip,
- origin,
- destination.

Database query:

- lấy danh sách `trip_seat`,
- loại các ghế đã có `booking_item` active bị chồng đoạn.

Bảng liên quan:

- `trip_seat`,
- `booking_item`,
- `trip_stop`.

### Giữ chỗ

Input:

- user,
- passenger,
- trip,
- seat,
- origin,
- destination.

Database action:

- tạo booking trạng thái `PENDING_PAYMENT`,
- tạo passenger snapshot,
- tạo booking item trạng thái `HELD`,
- đặt `expires_at` cho booking.

Điểm quan trọng:

- database phải chặn hai booking cùng giữ một ghế trên hai đoạn chồng nhau.

### Thanh toán thành công

Input:

- booking,
- payment provider reference.

Database action:

- tạo/cập nhật payment thành `SUCCEEDED`,
- chuyển booking thành `CONFIRMED`,
- chuyển booking item từ `HELD` sang `CONFIRMED`.

### Booking hết hạn

Scheduler tìm booking:

- trạng thái `PENDING_PAYMENT`,
- `expires_at < now()`.

Database action:

- booking chuyển `EXPIRED`,
- booking item chuyển `RELEASED`.

Ghế không cần cập nhật trực tiếp. Khi item không còn active, ghế tự được xem là trống cho đoạn đó.

## 10. Ràng buộc quan trọng

Các constraint nên có ở phase DDL:

- `station.code` unique.
- `route_stop(route_id, stop_sequence)` unique.
- `route_stop(route_id, station_id)` unique nếu mỗi station chỉ xuất hiện một lần trên route.
- `vehicle.code` unique.
- `seat_template(section_id, seat_label)` unique.
- `trip_stop(trip_id, stop_sequence)` unique.
- `trip_seat(trip_id, seat_label)` unique.
- `booking.booking_code` unique.
- `payment(provider, provider_payment_id)` unique khi provider payment id không null.
- `booking_item.origin_sequence < booking_item.destination_sequence`.

Constraint quan trọng nhất:

```text
Không cho cùng một trip seat có hai booking item active với đoạn đi bị overlap.
```

Trong PostgreSQL, constraint này có thể làm bằng exclusion constraint với range.

Đây là lý do database design này mạnh hơn cách chỉ unique `(trip_id, seat_id)`.

## 11. Index quan trọng

Không nên tạo index bừa. Index nên đi theo query thật.

Các index đáng có:

- `trip(route_id, departure_at)`: tìm chuyến theo tuyến/ngày.
- `trip_stop(station_id, scheduled_departure_at)`: tìm trip qua một station.
- `trip_stop(trip_id, stop_sequence)`: dựng lịch trình chuyến.
- `booking(user_id, created_at desc)`: lịch sử booking của user.
- `booking(status, expires_at)`: scheduler tìm booking hết hạn.
- `booking_item(trip_id, trip_seat_id)`: kiểm tra availability.

Index cho range overlap có thể do exclusion constraint tạo ra bằng GiST.

## 12. Hướng chia phase

### Phase 1A - Design document

Chốt mô hình bảng và quan hệ.

Kết quả:

- tài liệu này,
- ERD logic,
- danh sách bảng được duyệt.

### Phase 1B - DDL

Sau khi duyệt tài liệu, mới viết SQL.

Kết quả:

- file SQL tạo schema,
- constraints,
- indexes,
- seed data cơ bản.

### Phase 1C - JPA entities

Sau khi DDL ổn, tạo entity mapping.

Kết quả:

- entity,
- repository,
- enum,
- validation cơ bản.

### Phase 1D - CRUD/API

Tạo API quản trị dữ liệu nền:

- station,
- route,
- vehicle,
- trip.

Booking workflow nên làm sau khi dữ liệu nền đã chắc.

## 13. Mô hình bảng đề xuất

```text
station
route
route_stop

vehicle
vehicle_section
seat_template

trip
trip_stop
trip_seat
trip_fare

app_user
booking
booking_passenger
booking_item
payment
```

Đây là bộ bảng đủ mạnh cho phase đầu mà chưa bị quá tải.

## 14. Tóm tắt quyết định thiết kế

Thiết kế này chia database theo vòng đời nghiệp vụ:

- Master data trả lời câu hỏi: hệ thống có những điểm dừng và tuyến nào?
- Vehicle data trả lời câu hỏi: phương tiện có cấu trúc ghế ra sao?
- Trip data trả lời câu hỏi: ngày giờ cụ thể có chuyến nào chạy?
- Booking data trả lời câu hỏi: ai giữ ghế nào, trên đoạn nào, trạng thái gì?
- Payment data trả lời câu hỏi: booking đã được thanh toán thế nào?

Điểm đáng giá nhất của thiết kế là `booking_item` theo đoạn đi, không chỉ theo cả chuyến.

Nhờ đó project thể hiện được:

- relational database design tốt,
- PostgreSQL constraint mạnh,
- workflow booking thực tế,
- nền tảng concurrency đúng chỗ,
- khả năng mở rộng sang payment, ticket, refund, audit, notification sau này.

