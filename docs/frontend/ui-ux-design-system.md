# Hệ Thống Thiết Kế Giao Diện Tối Giản (UI/UX Design System)

Tài liệu này xác định các quy tắc thiết kế giao diện cho hệ thống **RailGo**, tuân thủ nghiêm ngặt tiêu chí: **Giao diện đơn giản nhất có thể (Minimalist, Functional & Usable)**.

---

## 1. Triết Lý Thiết Kế: "Tối Giản Để Tối Ưu"

1. **Nói không với sự rườm rà**:
   - Không sử dụng hiệu ứng đổ bóng quá đậm, không dùng chuyển động 3D phức tạp, không dùng gradient quá chói.
   - Mọi thành phần hiển thị trên màn hình đều phải phục vụ một mục đích thao tác cụ thể (tìm kiếm, chọn chuyến, chọn ghế, thanh toán, xem vé).
2. **Ưu tiên nội dung và khả năng đọc (Content-First & Scannability)**:
   - Các thông tin then chốt: **Giờ tàu chạy, Ga đi, Ga đến, Số ghế, Giá tiền, Trạng thái vé** phải nổi bật nhất.
   - Font chữ chuẩn hệ thống, kích thước tối thiểu từ 14px cho body text, độ tương phản cao trên nền trắng/nền navy.
3. **Phản hồi tức thì và minh bạch**:
   - Khi ghế bị giữ chỗ hoặc đã bán: Khóa nút bấm và đổi màu xám ngay lập tức.
   - Khi đơn hàng đang giữ chỗ: Hiển thị đồng hồ đếm ngược từng giây (`14:59` -> `00:00`) để người dùng chủ động thời gian.
   - Lỗi hiển thị rõ ràng, giải thích bằng tiếng Việt dễ hiểu.

---

## 2. Bảng Màu Chuẩn (Color Palette)

Hệ thống sử dụng bảng màu sắc đồng nhất với theme đã cấu hình trong `project-frontend/app/globals.css`:

```
+--------------------------------------------------------------------------------+
| Brand Navy      | #0A2540  | Màu nhận diện thương hiệu, dùng cho Header, Hero  |
| Primary Blue    | #0284C7  | Màu hành động chính (Nút bấm, Link, Ghế đang chọn)|
| Background Page | #F8FAFC  | Nền tổng thể trang web (Slate-50 sáng, dịu mắt)   |
| Card Surface    | #FFFFFF  | Nền các khối thẻ nội dung, viền xám nhẹ           |
+--------------------------------------------------------------------------------+
```

### Quy Chuẩn Màu Trạng Thái Nghiệp Vụ (Semantic Status Colors)

| Trạng thái | Mã màu Tailwind | Ý nghĩa trong hệ thống RailGo |
|------------|-----------------|-------------------------------|
| **Xanh lá (Success)** | `bg-emerald-50 text-emerald-700 border-emerald-200` | Vé đã thanh toán (`CONFIRMED`), Thanh toán thành công (`SUCCEEDED`), Chuyến đúng giờ, Tài khoản `ACTIVE` |
| **Vàng cam (Warning)** | `bg-amber-50 text-amber-700 border-amber-200` | Đơn hàng chờ thanh toán (`PENDING`), Ghế đang giữ chỗ (`HELD`), Chuyến đang lên tàu (`BOARDING`) |
| **Đỏ hồng (Destructive)** | `bg-rose-50 text-rose-700 border-rose-200` | Đơn đã hủy (`CANCELLED`), Hết hạn giữ chỗ (`EXPIRED`), Thanh toán thất bại (`FAILED`), Ghế bị khóa (`BLOCKED`) |
| **Xám (Neutral/Muted)** | `bg-slate-100 text-slate-700 border-slate-200` | Chuyến đã đến ga (`ARRIVED`), Vé đã giải phóng (`RELEASED`), Chuyến đã khởi hành (`DEPARTED`) |

---

## 3. Quy Chuẩn Sơ Đồ Ghế Tàu/Xe (Seat Map UX)

Sơ đồ ghế được thiết kế dạng lưới tối giản (CSS Grid) phản ánh dữ liệu `rowNumber` x `columnNumber`:

### Quy ước hiển thị ô ghế:
- Kích thước: `size-10` đến `size-12` (hình vuông bo góc nhẹ `rounded-md`).
- Nhãn: Chữ in hoa đậm mã ghế (ví dụ: `01`, `02`, `A1`, `B2`).
- 4 Trạng thái trực quan:
  1. **Ghế trống (`ACTIVE`)**: Nền trắng, viền xám `border-slate-300`, chữ đen. Di chuột hover đổi màu `hover:bg-sky-50`.
  2. **Ghế đang chọn**: Nền xanh dương `bg-primary`, chữ trắng đậm, viền đậm.
  3. **Ghế đã có người đặt / Đang giữ chỗ (`HELD` / `CONFIRMED`)**: Nền xám nhạt `bg-slate-150`, chữ xám mờ, gạch chéo nhẹ hoặc icon khóa. `cursor-not-allowed`.
  4. **Ghế bảo trì / Khóa (`BLOCKED`)**: Nền sọc chéo xám, không tương tác được.

```
       [ Đầu toa tàu / Buồng lái ]
       ---------------------------
        Cột 1   Cột 2   | Lối đi |   Cột 3   Cột 4
Hàng 1: [ 01 ]  [ 02 ]  |        |  [ 03 ]  [ 04 ]
Hàng 2: [ 05 ]  [ 06 ]  |        |  [ 07 ]  [ 08 ]
Hàng 3: [ 09 ]  [ 10 ]  |        |  [ 11 ]  [ 12 ]
...
       ---------------------------
       [ Đuôi toa tàu / Cửa lên ]
```

---

## 4. Thiết Kế Thẻ Vé Điện Tử (E-Ticket / Boarding Pass)

Thẻ vé điện tử là kết quả quan trọng nhất của hành khách. Thiết kế mô phỏng thẻ lên tàu hàng không / đường sắt hiện đại:

### Cấu trúc 2 phần (Dual-section Card):
1. **Phần Thân Vé (Chiếm 75% chiều rộng bên trái)**:
   - Header: Logo RailGo + Tên chuyến (Ví dụ: `Tàu Thống Nhất SE1`).
   - Khối lộ trình: Tên ga đi to đậm kèm giờ xuất phát ── [ Đường nối icon tàu ] ──> Tên ga đến to đậm kèm giờ đến.
   - Bảng 4 ô thông số: Toa tàu | Số ghế | Tên hành khách | Giá vé.
   - Ngày chạy tàu và các ghi chú an toàn.
2. **Phần Cuống Vé / Kiểm soát (Chiếm 25% chiều rộng bên phải)**:
   - Phân tách bằng đường nét đứt dọc (`border-dashed`).
   - Mã QR Code to rõ nét (`size-28`), quét nhanh bằng máy quét tại cổng soát vé.
   - Mã vé in hoa dạng mono: `TK-000001`.
   - Nút hành động: `[ In vé ]` (Tự động mở cửa sổ in trình duyệt).

---

## 5. Quy Chuẩn Responsive & Thiết Bị Di Động

- **Desktop (>= 1024px)**:
  - Header ngang đầy đủ menu.
  - Luồng tìm kiếm nằm ngang, sơ đồ ghế hiển thị toàn bộ toa xe trên cùng một màn hình.
  - Danh sách đơn hàng dạng bảng (`<table>`).
- **Mobile (< 768px)**:
  - Header rút gọn thành nút bấm Menu Hamburger mở ngăn kéo (Drawer).
  - Thanh tìm kiếm chuyển sang dạng xếp dọc từng hàng.
  - Sơ đồ ghế hỗ trợ vuốt cuộn ngang (horizontal scroll) hoặc chia nhỏ 10 hàng một lần.
  - Bảng đơn hàng chuyển sang dạng danh sách thẻ (Card list), mỗi đơn là một khối độc lập với nút hành động to, dễ bấm ngón tay.
  - **Sticky Bottom Action Bar**: Khi chọn ghế trên điện thoại, thanh tổng tiền và nút bấm "Tiếp tục" luôn ghim cố định ở đáy màn hình để không phải cuộn lên/xuống tìm nút.
