# Đặc tả Chi tiết Các Trang & Thanh Điều Hướng (Navigation & Pages)

Tài liệu này quy định cấu trúc điều hướng toàn diện và chi tiết giao diện cho tất cả các trang nằm trên thanh điều hướng (`SiteHeader`) và các trang nghiệp vụ liên quan của hệ thống **RailGo**.

---

## 1. Cấu trúc Thanh Điều Hướng Trên Cùng (`SiteHeader`)

Thanh Header được cố định trên cùng (`sticky top-0 z-50`), tone màu xanh than (`bg-[#0A2540]` / `bg-navy`), chữ trắng tối giản, phân chia thành 3 khu vực:

```
+------------------------------------------------------------------------------------------------------+
| [Icon] RailGo  |  Đặt vé    Lịch trình    Tra cứu vé    Đơn hàng & Vé của tôi  |  [Giỏ hàng (2)]  [User/Đăng nhập] |
+------------------------------------------------------------------------------------------------------+
```

### Bảng định tuyến các mục trên thanh Header

| Tên mục trên Header | Route URL | Loại trang | Trạng thái xác thực | Backend Endpoint chính |
|---------------------|-----------|------------|---------------------|------------------------|
| **Logo RailGo** | `/` | Trang chủ / Quick Search | Public | `GET /api/v1/stations`, `GET /api/v1/trips` |
| **1. Đặt vé** | `/dat-ve` (hoặc `/`) | Luồng đặt vé 5 bước | Public xem; Login khi thanh toán | `GET /api/v1/trips`, `GET /api/v1/vehicle-sections/{id}/seats`, `POST /api/v1/bookings/create` |
| **2. Lịch trình** | `/lich-trinh` | Bảng giờ tàu & tra tuyến | Public | `GET /api/v1/routes`, `GET /api/v1/routes/{id}`, `GET /api/v1/trips` |
| **3. Tra cứu vé** | `/tra-cuu-ve` | Tra cứu thẻ vé điện tử | Public | `GET /api/v1/tickets/by-code/{ticketCode}` |
| **4. Đơn hàng & vé của tôi** | `/ve-cua-toi` | Quản lý bookings & tickets | Yêu cầu đăng nhập (`X-User-Id`) | `GET /api/v1/bookings/me`, `GET /api/v1/tickets/me` |
| **5. Giỏ hàng (Chờ thanh toán)** | `/gio-hang` | Danh sách đơn `PENDING` | Yêu cầu đăng nhập (`X-User-Id`) | `GET /api/v1/bookings/me`, `POST /api/v1/bookings/{id}/cancel` |
| **6. Đăng nhập / Đăng ký** | `/dang-nhap`, `/dang-ky` | Xác thực người dùng | Khách vãng lai | `POST /api/v1/app-users` |
| **7. Tài khoản của tôi** | `/tai-khoan` | Hồ sơ người dùng | Yêu cầu đăng nhập (`X-User-Id`) | `GET /api/v1/app-users/{id}`, `PATCH /api/v1/app-users/{id}` |

---

## 2. Chi tiết Từng Trang Trên Thanh Điều Hướng

---

### Trang 1: Đặt vé (`/` và `/dat-ve`)

Trang cốt lõi của ứng dụng. Giao diện thiết kế theo mô hình **Luồng 5 bước tuần tự (Stepper Flow)** tối giản, rõ ràng, không làm người dùng bị rối.

#### Sơ đồ các bước trong luồng đặt vé:
```
[Bước 1: Tìm chuyến] ──> [Bước 2: Chọn chuyến] ──> [Bước 3: Chọn toa & ghế] ──> [Bước 4: Nhập hành khách] ──> [Bước 5: Giữ chỗ & Thanh toán]
```

#### Chi tiết từng bước:

##### Bước 1: Tìm kiếm chuyến (`Search Panel`)
- **Giao diện**:
  - Loại chuyến: Radio button [ Một chiều ] / [ Khứ hồi ].
  - Loại phương tiện: Dropdown [ Tất cả phương tiện ] / [ Tàu hỏa (TRAIN) ] / [ Xe khách (BUS) ].
  - Ga đi & Ga đến: Input có Autocomplete, lấy danh sách ga từ API Backend. Nút hoán đổi (Swap) 2 ga ở giữa.
  - Ngày đi: Input date (chỉ chọn từ hôm nay trở đi).
  - Ngày về: Input date (chỉ kích hoạt khi chọn Khứ hồi).
  - Nút bấm: "Tìm chuyến tàu" (màu cam/xanh nổi bật, icon kính lúp).
- **Backend API gọi**:
  - `GET /api/v1/stations?status=true&size=100`: Lấy danh sách toàn bộ ga hoạt động để đưa vào gợi ý Autocomplete.
- **Tương tác**:
  - Khi người dùng bấm "Tìm chuyến", URL sẽ push các query params: `/dat-ve?fromStationId=...&toStationId=...&departureDate=2026-10-25&type=TRAIN` để có thể share link hoặc F5 không mất kết quả.

##### Bước 2: Danh sách chuyến đi (`Trip Selection`)
- **Giao diện tối giản**:
  - Bảng hoặc danh sách Card các chuyến đi thỏa mãn điều kiện.
  - Mỗi thẻ chuyến tàu hiển thị:
    - Mã chuyến (`tripCode`, ví dụ: `SE1`, `SE3`, `HP1`).
    - Giờ khởi hành (`departureAt`) ──> Giờ đến (`arrivalAt`).
    - Thời gian chạy dự tính (tính chênh lệch giờ: VD: `6 giờ 15 phút`).
    - Trạng thái chuyến: Badge `Đang bán vé` (SCHEDULED).
    - Mức giá tham khảo: "Chỉ từ xxx.000 đ".
    - Nút bấm: `[ Chọn chuyến ]`.
- **Backend API gọi**:
  - `GET /api/v1/trips?status=SCHEDULED&departure_from=2026-10-25T00:00:00Z&departure_to=2026-10-25T23:59:59Z`: Lấy danh sách chuyến chạy trong ngày.
  - Trường hợp lọc theo tuyến: Nếu biết `routeId` từ cặp ga đi - ga đến, truyền thêm param `route_id`.

##### Bước 3: Chọn toa và chọn ghế (`Seat Selection`)
- **Giao diện tối giản**:
  - **Thanh chọn Toa xe (Carriage Selector)**: Dãy các tab hoặc khối nút bấm ngang đại diện cho các toa (`sections`):
    - Ví dụ: `[ Toa 1: Ngồi mềm ]`, `[ Toa 2: Giường nằm ]`, `[ Toa 3: Giường nằm ]`...
    - Kèm nhãn số ghế còn trống của từng toa.
  - **Sơ đồ ghế toa xe (Seat Map Grid)**:
    - Bố cục dạng lưới dựa vào trường `rowNumber` và `columnNumber` từ Backend.
    - Giữa các hàng có lối đi ở giữa (Aisle).
    - Mỗi ô ghế hiển thị: `seatLabel` (Ví dụ: `01`, `02`, `12A`, `12B`) + Giá vé.
    - Màu sắc tối giản:
      - **Màu trắng/viền xám**: Ghế trống (`ACTIVE`), có thể bấm chọn.
      - **Màu xanh dương đậm (Primary)**: Ghế người dùng đang chọn.
      - **Màu xám nhạt/khóa**: Ghế đã bán hoặc đang bị giữ chỗ (`BLOCKED` hoặc đã có ticket `HELD`/`CONFIRMED`). Không bấm được.
  - **Thanh tóm tắt ghế đã chọn (Sticky Bottom Bar)**:
    - Danh sách ghế đang chọn: VD `SE1: Toa 02 - Ghế 15, Ghế 16`.
    - Tạm tính tiền: `700.000 đ`.
    - Nút: `[ Tiếp tục nhập thông tin khách -> ]`.
- **Backend API gọi**:
  - `GET /api/v1/vehicles/{vehicleId}/sections`: Lấy danh sách các toa của phương tiện.
  - `GET /api/v1/vehicle-sections/{sectionId}/seats?size=100`: Lấy danh sách toàn bộ ghế trong toa được chọn kèm `rowNumber`, `columnNumber`, `seatLabel`, `seatClass`, `seatType`.

##### Bước 4: Nhập thông tin hành khách (`Passenger Details Form`)
- **Giao diện tối giản**:
  - Tự động sinh ra số lượng form tương ứng với số ghế đã chọn ở Bước 3.
  - Mỗi hành khách là 1 khối thẻ có tiêu đề: `Hành khách 1 (Ghế 15 - Toa 2)`.
  - Các ô nhập liệu (khớp đúng `PassengerRequest` của Backend):
    - **Họ đệm (`lastName`)**: Text input (bắt buộc).
    - **Tên (`firstName`)**: Text input (bắt buộc).
    - **Số CMND / CCCD / Giấy khai sinh (`identityNumber`)**: Text input (bắt buộc).
    - **Đối tượng hành khách (`passengerType`)**: Dropdown chọn `ADULT` (Người lớn) hoặc `CHILDREN` (Trẻ em).
    - **Số điện thoại (`phone`)**: Text input (không bắt buộc, định dạng quốc tế/Việt Nam).
    - **Email nhận vé (`email`)**: Text input (không bắt buộc).
  - Tích chọn: "Sao chép thông tin liên hệ cho tất cả hành khách còn lại" (giúp nhập nhanh).
  - Nút: `[ Quay lại chọn ghế ]` | `[ Xác nhận & Tạo đơn giữ chỗ ]`.

##### Bước 5: Giữ chỗ & Thanh toán (`Review & Mock Payment`)
- **Giao diện tối giản**:
  - Khi bấm "Tạo đơn", hệ thống gọi API `POST /api/v1/bookings/create`.
  - Nếu thành công, Backend tạo Booking ở trạng thái `PENDING` và trả về `BookingDetailResponse` kèm hạn thanh toán `expiresAt` (mặc định 15 phút).
  - Màn hình hiển thị:
    - **Banner đếm ngược màu vàng**: `Thời gian giữ chỗ còn lại: 14:59`. Hết giờ đơn tự động bị hủy.
    - **Tóm tắt đơn hàng**: Mã đơn (`bookingCode`), Hành trình (Ga đi -> Ga đến), Danh sách vé (`seatLabel`, `priceAmount`, tên khách).
    - **Tổng số tiền cần thanh toán**: Hiển thị to, rõ ràng (ví dụ: `700.000 đ`).
    - **Chọn phương thức thanh toán**:
      - Radio 1: Chuyển khoản ngân hàng / QR VietQR (mô phỏng).
      - Radio 2: Cổng thanh toán trực tuyến (mô phỏng).
    - **Nút hành động**:
      - Nút 1: `[ Hủy đơn đặt vé ]` (Gọi `POST /api/v1/bookings/{id}/cancel`).
      - Nút 2: `[ Thanh toán ngay ]` -> Thực hiện tạo Payment (`POST /api/v1/bookings/{id}/payments`) và gọi Mock Success (`POST /api/v1/payments/{paymentId}/mock-success`).
  - Sau khi thanh toán thành công: Hiển thị màn hình chúc mừng, mã vé điện tử và nút `[ Xem vé của tôi ]` hoặc `[ In vé ]`.

---

### Trang 2: Lịch trình (`/lich-trinh`)

Trang giúp hành khách tra cứu giờ tàu chạy, tuyến đường và các ga dừng trung gian mà không cần phải thực hiện đặt vé ngay.

#### Bố cục trang:
```
+------------------------------------------------------------------------------------------------------+
| [Bộ lọc: Tuyến đường / Ga đi / Ga đến / Ngày chạy / Loại tàu-xe]                                     |
+------------------------------------------------------------------------------------------------------+
| BẢNG LỊCH TRÌNH CHẠY TÀU                                                                              |
| Mã tàu | Tuyến đường         | Giờ đi  | Giờ đến | Trạng thái    | Chi tiết dừng các ga             |
| SE1    | Hà Nội -> Sài Gòn   | 06:00   | 15:30   | Đúng giờ      | [Xem 12 ga dừng] (Accordion/Pop) |
| SE3    | Hà Nội -> Sài Gòn   | 19:20   | 05:00   | Đang đón khách| [Xem 14 ga dừng]                 |
| HP1    | Hà Nội -> Hải Phòng | 06:10   | 08:35   | Đúng giờ      | [Xem 4 ga dừng]                  |
+------------------------------------------------------------------------------------------------------+
```

#### Chi tiết tính năng:
1. **Bộ lọc lịch trình**:
   - Chọn tuyến đường (`Route`): Lấy từ danh sách `GET /api/v1/routes?isActive=true`.
   - Chọn loại phương tiện: Tàu hỏa (`RAILWAY`) hoặc Xe khách (`BUS`).
   - Lọc theo ngày khởi hành.
2. **Bảng dữ liệu chuyến đi (`Trips Table`)**:
   - Cột 1: Mã chuyến tàu (`tripCode`).
   - Cột 2: Tên tuyến (`Route name`, ví dụ: Hà Nội - Hải Phòng, Bắc - Nam).
   - Cột 3: Thời điểm khởi hành (`departureAt`) định dạng `HH:mm - DD/MM/YYYY`.
   - Cột 4: Thời điểm đến (`arrivalAt`).
   - Cột 5: Trạng thái chuyến (`TripStatus`):
     - `SCHEDULED`: Xanh dương nhạt (Lên lịch).
     - `BOARDING`: Vàng (Đang lên tàu / đón khách).
     - `DEPARTED`: Tím (Đã khởi hành).
     - `ARRIVED`: Xanh lá (Đã đến ga).
     - `CANCELLED`: Đỏ (Đã hủy chuyến).
   - Cột 6: Hành động:
     - Nút `[ Xem trạm dừng ]`: Mở Drawer hoặc Modal hiển thị danh sách ga dừng trung gian lấy từ `GET /api/v1/routes/{routeId}` (mỗi trạm gồm tên ga, thứ tự dừng `stopSequence`, địa chỉ ga).
     - Nút `[ Đặt vé chuyến này ]`: Chuyển thẳng sang trang `/dat-ve?tripId=...` để chọn ghế.

---

### Trang 3: Tra cứu vé (`/tra-cuu-ve`)

Trang độc lập, cho phép bất kỳ hành khách nào (dù chưa đăng nhập) kiểm tra thông tin vé điện tử để chuẩn bị lên tàu hoặc in thẻ lên tàu.

#### Bố cục 2 trạng thái:
1. **Trạng thái 1: Form tra cứu (Đã có sẵn giao diện mẫu trong dự án)**
   - Cột trái: Khối giới thiệu thương hiệu RailGo, nhắc nhở bảo mật, hướng dẫn sử dụng mã vé và mã QR.
   - Cột phải: Form nhập liệu tối giản:
     - Ô 1: **Mã vé (`ticketCode`)** (Ví dụ: `TK-000001` hoặc mã booking `BK-000001`).
     - Ô 2: **Số điện thoại hoặc Email** liên hệ lúc đặt vé (để bảo mật quyền xem vé).
     - Nút bấm: `[ Tìm vé ]`.
2. **Trạng thái 2: Thẻ vé điện tử chính thức (E-Ticket / Boarding Pass)**
   - Header thẻ vé: Logo đường sắt RailGo, Mã vé in đậm, Badge trạng thái vé:
     - `CONFIRMED`: Xanh lá (Đã xác nhận / Hợp lệ lên tàu).
     - `HELD`: Vàng cam (Đang giữ chỗ / Chờ thanh toán).
     - `RELEASED`: Xám/Đỏ (Vé đã bị hủy hoặc hoàn trả).
   - Nội dung thẻ:
     - Khối hành trình: Ga khởi hành (Giờ đi, ngày đi) ── [ Icon Tàu / Mã chuyến ] ──> Ga đến.
     - Khối vị trí: Toa tàu số mấy, Số ghế (`seatLabel`), Hạng ghế (`seatClass`), Loại ghế (`SEAT` / `BED`).
     - Khối hành khách: Họ tên hành khách, Đối tượng (`Người lớn` / `Trẻ em`), Giấy tờ tùy thân.
     - Khối tài chính: Giá vé (`priceAmount` đ), Tình trạng thanh toán.
   - Khối kiểm soát lên tàu:
     - **Mã QR Code**: Sinh mã QR chứa chuỗi `ticketCode` để nhân viên soát vé quét tại cửa ga.
     - Lời nhắc: *"Vui lòng xuất trình mã QR này kèm theo CCCD/Hộ chiếu bản gốc cho nhân viên soát vé trước giờ tàu chạy tối thiểu 20 phút."*
   - Thanh nút bấm tiện ích:
     - `[ In vé / Lưu PDF ]`: Gọi lệnh `window.print()` với CSS `@media print` được tối ưu sẵn thẻ vé.
     - `[ Tra cứu vé khác ]`: Đưa form về trạng thái ban đầu.
- **Backend API gọi**:
  - `GET /api/v1/tickets/by-code/{ticketCode}`.
  - Xử lý lỗi: Nếu không tìm thấy vé hoặc mã vé không tồn tại -> hiển thị thông báo lỗi màu đỏ: *"Không tìm thấy thông tin vé. Vui lòng kiểm tra lại mã vé hoặc thông tin liên hệ."*

---

### Trang 4: Đơn hàng & Vé của tôi (`/ve-cua-toi`)

Trang tổng hợp dành cho người dùng đã đăng nhập để quản lý toàn bộ các giao dịch đặt chỗ và vé tàu của mình.

#### Bố cục trang:
Bố cục thẻ Tabs phân chia rõ ràng 2 nghiệp vụ:

```
[ Tab 1: Đơn hàng của tôi (Bookings) ]    [ Tab 2: Vé điện tử của tôi (Tickets) ]
```

#### Chi tiết từng Tab:

##### Tab 1: Đơn hàng của tôi (`Bookings`)
- **Backend API gọi**: `GET /api/v1/bookings/me` (Header `X-User-Id`).
- **Giao diện**:
  - Bảng danh sách đơn hàng được sắp xếp theo thời gian mới nhất:
    - **Mã đơn (`bookingCode`)**: Font mono (VD: `BK-000001`).
    - **Ngày tạo (`createdAt`)**: Định dạng ngày giờ Việt Nam.
    - **Tổng tiền (`totalAmount`)**: Hiển thị rõ số tiền (VNĐ).
    - **Trạng thái đơn (`status`)**:
      - `PENDING`: Vàng (Chờ thanh toán). Có thêm text nhỏ đếm ngược thời gian hết hạn (`expiresAt`).
      - `CONFIRMED`: Xanh lá (Đã thanh toán thành công).
      - `CANCELLED`: Xám (Đã hủy).
      - `EXPIRED`: Đỏ nhạt (Hết hạn giữ chỗ).
    - **Hành động**:
      - Nút `[ Chi tiết ]`: Mở trang hoặc Modal xem chi tiết đơn hàng `GET /api/v1/bookings/{id}` (bao gồm danh sách từng vé, danh sách hành khách, lịch sử thanh toán).
      - Nút `[ Thanh toán ]`: Nếu đơn `PENDING` và còn hạn, chuyển thẳng sang màn hình thanh toán.
      - Nút `[ Hủy đơn ]`: Nếu đơn `PENDING`, bấm nút sẽ hiện dialog xác nhận và gọi `POST /api/v1/bookings/{id}/cancel`.
  - Trạng thái rỗng (Empty state): *"Bạn chưa có đơn đặt vé nào. [ Đặt vé ngay ]"*

##### Tab 2: Vé điện tử của tôi (`Tickets`)
- **Backend API gọi**: `GET /api/v1/tickets/me` (Header `X-User-Id`).
- **Giao diện**:
  - Danh sách dạng lưới các thẻ vé (Vé đã xác nhận đi tàu):
    - Mã vé (`ticketCode`), Mã chuyến tàu.
    - Hành trình: Ga đi ──> Ga đến.
    - Vị trí: Ghế `seatLabel`, Giá vé `priceAmount`.
    - Trạng thái vé: `CONFIRMED` / `HELD` / `RELEASED`.
    - Nút bấm: `[ Xem thẻ vé & Mã QR ]` (mở xem giao diện E-ticket như trang tra cứu vé).

---

### Trang 5: Giỏ hàng / Chờ thanh toán (`/gio-hang`)

Nơi lưu giữ các đơn đặt chỗ đang trong trạng thái `PENDING` (đang giữ ghế) của người dùng hiện tại.

#### Đặc thù nghiệp vụ Backend:
Backend áp dụng chính sách giữ chỗ có thời hạn (`BOOKING_HOLD_DURATION = 15 phút`). Nếu người dùng không thanh toán trong thời gian này, các vé tạm giữ (`HELD`) sẽ bị giải phóng (`RELEASED`) để người khác có thể đặt.

#### Giao diện tối giản:
- **Badge số lượng trên Header**: Đếm số đơn hàng `PENDING` còn hiệu lực.
- **Nội dung trang**:
  - Nếu không có đơn nào: Hiển thị icon giỏ hàng trống + thông báo: *"Bạn không có đơn giữ chỗ nào đang chờ thanh toán."*
  - Nếu có đơn chờ thanh toán:
    - Thẻ thông báo nổi bật kèm **Đồng hồ đếm ngược**: `Đơn hàng BK-000001 sẽ hết hạn giữ chỗ sau: [ 11:42 ]`.
    - Bảng tóm tắt các vé đang giữ trong đơn: Tên hành khách, số ghế, chuyến tàu, đơn giá.
    - Tổng tiền cần thanh toán.
    - Khối thanh toán nhanh:
      - Nút 1: `[ Hủy giữ chỗ ]` (Gọi `POST /api/v1/bookings/{id}/cancel`). Ghế được trả lại kho vé ngay lập tức.
      - Nút 2: `[ Thanh toán ngay ]` (Tạo payment và thanh toán mock `POST /api/v1/payments/{id}/mock-success`). Sau khi thành công, chuyển trạng thái đơn sang `CONFIRMED` và đưa người dùng đến trang vé của tôi.

---

### Trang 6 & 7: Đăng nhập (`/dang-nhap`), Đăng ký (`/dang-ky`) & Tài khoản (`/tai-khoan`)

Quản lý hồ sơ và danh tính người dùng trong hệ thống.

#### 1. Đăng ký (`/dang-ky`)
- Form đơn giản gồm các trường tương ứng `AppUserCreateRequest`:
  - Họ (`lastName`), Tên (`firstName`).
  - Email (`email`).
  - Số điện thoại (`phone`).
  - Mật khẩu & Nhập lại mật khẩu.
  - Checkbox: *"Đồng ý với Điều khoản dịch vụ & Chính sách bảo mật"*.
- Hành động: Gửi dữ liệu tạo tài khoản `POST /api/v1/app-users`. Khi thành công, lưu thông tin user vào Context/LocalStorage và chuyển hướng về trang chủ hoặc tiếp tục bước đặt vé còn dở.

#### 2. Đăng nhập (`/dang-nhap`)
- Form đơn giản:
  - Email đăng nhập.
  - Mật khẩu.
  - Checkbox: *"Ghi nhớ đăng nhập"*.
  - Khối **Bộ chuyển đổi tài khoản Demo (Dev Quick Switcher)**:
    - Giúp người dùng hoặc người test có thể bấm 1 nút để đăng nhập ngay bằng tài khoản mẫu mà không cần gõ (tiện lợi cho việc chấm bài / demo portfolio).
    - Ví dụ: `[ Đăng nhập với User Demo ]` | `[ Đăng nhập với Admin Demo ]`.

#### 3. Tài khoản của tôi (`/tai-khoan`)
- Hiển thị thông tin hồ sơ:
  - ID định danh (`UUID`).
  - Họ và tên, Email, Số điện thoại.
  - Vai trò (`role`: `USER` hoặc `ADMIN`).
  - Trạng thái tài khoản (`status`: `ACTIVE`).
- Cho phép chỉnh sửa thông tin liên hệ: Họ tên, số điện thoại (`PATCH /api/v1/app-users/{id}`).
- Nút `[ Đăng xuất ]`: Xóa session khỏi LocalStorage/Cookie, đưa header Header `X-User-Id` về rỗng.

---

## 3. Bản đồ chuyển đổi trạng thái & Điều hướng (User Flow Map)

```mermaid
flowchart TD
    Home["Trang chủ (/)<br/>Quick Search"] --> Search["Đặt vé (/dat-ve)<br/>Bước 1: Tìm chuyến"]
    Search --> SelectTrip["Bước 2: Chọn chuyến<br/>GET /api/v1/trips"]
    SelectTrip --> SelectSeat["Bước 3: Chọn toa & ghế<br/>GET /vehicle-sections/seats"]
    SelectSeat --> InputPassenger["Bước 4: Nhập hành khách<br/>Passenger Form"]
    InputPassenger --> CreateBooking["POST /api/v1/bookings/create<br/>Tạo đơn giữ chỗ"]
    CreateBooking --> PendingHold["Bước 5: Giữ chỗ 15 phút<br/>Booking PENDING (/gio-hang)"]
    PendingHold -->|Bấm Thanh toán| PaySuccess["Mock Pay Success<br/>POST /payments/mock-success"]
    PendingHold -->|Bấm Hủy hoặc Hết hạn| Cancelled["Hủy giữ chỗ<br/>POST /bookings/cancel"]
    PaySuccess --> Confirmed["Đơn CONFIRMED<br/>Tạo vé chính thức"]
    Confirmed --> ViewTicket["Xem vé điện tử & QR<br/>/tra-cuu-ve hoặc /ve-cua-toi"]

    NavSchedule["Lịch trình (/lich-trinh)"] -->|Xem trạm dừng| RouteDetail["Modal trạm dừng<br/>GET /routes/{id}"]
    NavSchedule -->|Đặt vé ngay| SelectTrip

    NavLookup["Tra cứu vé (/tra-cuu-ve)"] -->|Nhập mã vé| TicketResult["Xem E-Ticket & QR<br/>GET /tickets/by-code"]

    NavMyBookings["Đơn hàng của tôi (/ve-cua-toi)"] -->|Tab Đơn hàng| BookingList["GET /bookings/me"]
    NavMyBookings -->|Tab Vé điện tử| TicketList["GET /tickets/me"]
```
