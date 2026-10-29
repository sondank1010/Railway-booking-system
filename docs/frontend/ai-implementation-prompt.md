# Prompt Mẫu Để Giao Việc Cho AI Lập Trình Frontend (AI Master Prompt)

> **Hướng dẫn dành cho Bạn (User)**: Khi bạn muốn giao dự án này cho một con AI khác (như Claude 3.7 Sonnet, ChatGPT o3-mini, Cursor, Copilot, hay một phiên bản AI mới), hãy copy toàn bộ nội dung trong khung dưới đây và gửi cho nó. Con AI mới sẽ nắm bắt ngay 100% bối cảnh, tài liệu và lộ trình lập trình mà không cần bạn phải giải thích lại từ đầu.

---

```markdown
Chào AI, bạn là Senior Frontend Engineer phụ trách phát triển hoàn thiện giao diện Web cho dự án **RailGo — Hệ thống Đặt Vé Tàu Hỏa & Xe Khách**.

### 1. BỐI CẢNH DỰ ÁN & TECH STACK
- **Cấu trúc Repository**: Monorepo gồm 2 thư mục chính:
  - `project-backend/`: Monolithic Java 21 + Spring Boot 3.5.x + PostgreSQL (Source of Truth nghiệp vụ).
  - `project-frontend/`: Next.js (App Router), React 19, TypeScript, Tailwind CSS, shadcn/ui foundation (`@/components/ui/`), Lucide Icons.
- **Thư mục tài liệu nghiệp vụ đã có**:
  - `docs/frontend/README.md`: Tổng quan kiến trúc & Tech stack.
  - `docs/frontend/navigation-and-pages.md`: **Đặc tả chi tiết toàn bộ các trang trên thanh điều hướng (SiteHeader) và luồng đặt vé 5 bước**.
  - `docs/frontend/api-contracts-and-types.md`: Danh mục 10 Controller Backend, TypeScript interfaces, Enums chuẩn Java và mẫu API Client.
  - `docs/frontend/ui-ux-design-system.md`: Quy chuẩn thiết kế giao diện tối giản, bảng màu, sơ đồ ghế, thẻ vé điện tử và responsive.

### 2. NGUYÊN TẮC THIẾT KẾ BẮT BUỘC
1. **Giao diện đơn giản nhất có thể (Minimalist & Functional)**: Không dùng animation 3D rườm rà. Bố cục phẳng, sạch sẽ, thẻ card bo góc nhẹ, bảng dữ liệu rõ ràng, dễ nhìn, tốc độ tải nhanh.
2. **Tuân thủ đúng 100% Backend API**: Mọi trường dữ liệu, validation, mã trạng thái (TripStatus, BookingStatus, TicketStatus, PaymentStatus) phải khớp chính xác với DTOs của Spring Boot. Không tự chế thêm endpoint backend ảo.
3. **Cơ chế Xác thực (Auth)**: Backend hiện dùng Header `X-User-Id` để định danh người dùng. Hãy tạo API client tự động gắn header này từ LocalStorage/Cookie, đồng thời hỗ trợ bộ chuyển đổi tài khoản Demo (User Demo / Admin Demo) để test luồng mượt mà.

### 3. CÁC TRANG CẦN TRIỂN KHAI THEO THANH ĐIỀU HƯỚNG (SITEHEADER)
1. **Đặt vé (`/dat-ve` và `/`)**: Luồng 5 bước tuần tự:
   - Bước 1: Tìm kiếm chuyến (lấy ga từ `GET /api/v1/stations`).
   - Bước 2: Danh sách chuyến đi (`GET /api/v1/trips`).
   - Bước 3: Sơ đồ chọn toa xe (`GET /api/v1/vehicles/{id}/sections`) và chọn ghế lưới (`GET /api/v1/vehicle-sections/{id}/seats`).
   - Bước 4: Nhập thông tin hành khách (`PassengerRequest`: họ tên, CCCD, loại khách ADULT/CHILDREN, SĐT, email).
   - Bước 5: Tạo đơn giữ chỗ (`POST /api/v1/bookings/create`) và thanh toán mock (`POST /api/v1/payments/{id}/mock-success`).
2. **Lịch trình (`/lich-trinh`)**: Bảng giờ tàu chạy theo tuyến, xem các trạm dừng của tuyến (`GET /api/v1/routes/{id}`).
3. **Tra cứu vé (`/tra-cuu-ve`)**: Nhập mã vé (`TK-000001`) -> Hiển thị Boarding Pass / Vé điện tử có mã QR và nút In vé.
4. **Đơn hàng & Vé của tôi (`/ve-cua-toi`)**:
   - Tab 1: Đơn hàng (`GET /api/v1/bookings/me`) -> Xem chi tiết, nút Thanh toán ngay nếu PENDING, nút Hủy đơn (`POST /api/v1/bookings/{id}/cancel`).
   - Tab 2: Vé điện tử (`GET /api/v1/tickets/me`) -> Danh sách vé của user kèm mã QR.
5. **Giỏ hàng (Chờ thanh toán) (`/gio-hang`)**: Hiển thị đơn PENDING đang giữ chỗ trong 15 phút, đồng hồ đếm ngược từng giây (`expiresAt`), nút Thanh toán ngay hoặc Hủy giữ chỗ.
6. **Đăng nhập & Đăng ký (`/dang-nhap`, `/dang-ky`)**: Tạo user `POST /api/v1/app-users`, lưu UUID vào session, hỗ trợ nút Quick Login với tài khoản mẫu.

### 4. LỘ TRÌNH THỰC HIỆN ĐỀ XUẤT (STEP-BY-STEP)
- **Bước 1**: Đọc kỹ các tài liệu trong `docs/frontend/`.
- **Bước 2**: Tạo file `lib/api-client.ts` và `lib/types/` dựa trên `docs/frontend/api-contracts-and-types.md`.
- **Bước 3**: Cập nhật `SiteHeader` trong `components/site-header.tsx` để liên kết đúng URL của tất cả các trang.
- **Bước 4**: Triển khai các trang độc lập trước: Trang Lịch trình (`/lich-trinh`) và Tra cứu vé (`/tra-cuu-ve`).
- **Bước 5**: Triển khai trang Đơn hàng của tôi (`/ve-cua-toi`) và Giỏ hàng chờ thanh toán (`/gio-hang`).
- **Bước 6**: Triển khai hoàn thiện luồng 5 bước Đặt vé (`/dat-ve`).
- **Bước 7**: Chạy `npm run build` hoặc `npm run dev` để kiểm tra độ trơn tru, không có lỗi TypeScript hay vỡ layout.

Hãy bắt đầu bằng việc đọc tài liệu trong `docs/frontend/` và xác nhận bạn đã hiểu rõ kiến trúc để bắt tay vào triển khai từng phần!
```
