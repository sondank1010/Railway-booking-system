# Tài liệu Thiết kế & Triển khai Frontend — RailGo Booking System

> **Cập nhật xác thực:** Backend hiện dùng JWT, không dùng `X-User-Id` hay chọn
> tài khoản demo. Luồng đăng ký/đăng nhập/tạo hồ sơ đã được tích hợp; xem
> [auth-flow.md](./auth-flow.md) để có hợp đồng hiện tại. Các mô tả actor/session
> giả lập bên dưới là thiết kế cũ, không dùng để triển khai xác thực.

> **Dành cho AI Developer / Frontend Engineer**: Tài liệu này đóng vai trò là Blueprint kỹ thuật hoàn chỉnh để triển khai toàn bộ giao diện và logic Frontend (Next.js App Router) cho hệ thống đặt vé tàu/xe **RailGo**, kết nối trực tiếp với Monolithic Spring Boot Backend đã có sẵn.

---

## 1. Mục tiêu & Triết lý thiết kế

1. **Triết lý giao diện**: **Đơn giản nhất có thể (Minimalist, Clean & Functional)**.
   - Không lạm dụng hiệu ứng animation phức tạp, không dùng 3D rườm rà.
   - Tập trung vào tính tiện dụng: Dễ tìm kiếm, dễ nhìn thông tin chuyến/ghế, form rõ ràng, trạng thái vé/đơn hàng minh bạch.
   - Ưu tiên layout thẻ (Card), bảng dữ liệu (Table), sơ đồ ghế dạng lưới (Grid), thanh tiến trình (Stepper) rõ ràng.
2. **Nguồn chân lý (Source of Truth)**: **Spring Boot Backend API**.
   - Mọi thực thể, trường dữ liệu, validation rule, trạng thái và quy trình đặt vé/thanh toán phải phản ánh đúng 100% 10 Controllers đã có trong backend.
   - Hiện tại các dữ liệu đang hardcode ở file `project-frontend/lib/sample-data.ts` sẽ được thay thế từng bước bằng việc gọi API thật từ Backend.
3. **Môi trường hoạt động**:
   - Backend Base URL: `http://localhost:8080` (hoặc cấu hình qua biến môi trường `NEXT_PUBLIC_API_URL`).
   - Định danh người dùng hiện tại: Sử dụng Header `X-User-Id: <UUID>` cho các endpoint nghiệp vụ cần xác thực (Booking, Ticket, Payment).

---

## 2. Tech Stack Frontend

- **Framework**: [Next.js](https://nextjs.org/) (App Router, React 19).
- **Ngôn ngữ**: TypeScript với Strict Type Checking.
- **Styling**: [Tailwind CSS v4](https://tailwindcss.com/) kết hợp utility helper `cn` (`clsx` + `tailwind-merge`).
- **Icons**: [Lucide React](https://lucide.dev/).
- **UI Components Foundation**: shadcn/ui phong cách New York (nằm trong `@/components/ui/`: Button, Input, Badge, Checkbox, Label, Dialog, Tabs...).
- **State Management & Caching**: React State (`useState`, `useReducer`), Context API cho Session/User, hoặc `tanstack/react-query` / `SWR` nếu cần cache request.

---

## 3. Cấu trúc bộ tài liệu hướng dẫn (`docs/frontend/`)

Bộ tài liệu này được chia thành 5 tài liệu thành phần độc lập nhưng liên kết chặt chẽ:

1. [**README.md**](./README.md): Tổng quan kiến trúc, tech stack, triết lý thiết kế và mục lục tài liệu.
2. [**navigation-and-pages.md**](./navigation-and-pages.md): **(Trọng tâm chi tiết)** Đặc tả toàn diện từng trang trên thanh điều hướng trên cùng (SiteHeader), luồng đặt vé 5 bước, giỏ hàng đếm ngược, đơn hàng của tôi, tra cứu vé và xác thực.
3. [**api-contracts-and-types.md**](./api-contracts-and-types.md): Bảng ánh xạ chi tiết 10 Backend Controller, Request/Response DTOs, Enums chuẩn Java, và thư viện API client TypeScript.
4. [**ui-ux-design-system.md**](./ui-ux-design-system.md): Quy chuẩn thiết kế giao diện tối giản (Minimalist Design System), bảng màu, typography, responsive layout, và quy chuẩn hiển thị trạng thái (Badge colors).
5. [**ai-implementation-prompt.md**](./ai-implementation-prompt.md): Prompt mẫu chuẩn chỉnh để người dùng copy-paste và feed trực tiếp cho AI khác (Claude, ChatGPT, Copilot) triển khai code từng module.

---

## 4. Danh sách 10 Controller Backend được kết nối

| # | Controller Backend | Base Path | Chức năng chính trên Frontend |
|---|--------------------|-----------|--------------------------------|
| 1 | `TripController` | `/api/v1/trips` | Tìm kiếm chuyến tàu/xe, lọc theo tuyến, ngày giờ, xem chi tiết chuyến |
| 2 | `RouteController` | `/api/v1/routes` | Danh sách tuyến chạy, xem các trạm dừng (`stops`) của tuyến cho trang Lịch trình |
| 3 | `StationController` | `/api/v1/stations` | Autocomplete / Dropdown chọn Ga đi, Ga đến |
| 4 | `VehicleController` | `/api/v1/vehicles` | Xem thông tin đoàn tàu/xe khách và danh sách toa/khoang (`sections`) |
| 5 | `VehicleSectionController` | `/api/v1/vehicle-sections` | Lấy danh sách ghế trong toa (`/seats`) để vẽ sơ đồ ghế |
| 6 | `SeatTemplateController` | `/api/v1/seats` | Chi tiết mẫu ghế / phân hạng ghế (`seatClass`, `seatType`) |
| 7 | `BookingController` | `/api/v1/bookings` | Tạo đơn giữ chỗ (`/create`), xem đơn của tôi (`/me`), chi tiết (`/{id}`), hủy đơn (`/{id}/cancel`), tạo thanh toán |
| 8 | `TicketController` | `/api/v1/tickets` | Danh sách vé của tôi (`/me`), chi tiết vé (`/{id}`), tra cứu vé theo mã vé (`/by-code/{code}`) |
| 9 | `PaymentController` | `/api/v1/payments` | Xem thông tin payment, thực hiện Mock thanh toán thành công (`/mock-success`), hủy payment (`/cancel`) |
| 10 | `AppUserController` | `/api/v1/app-users` | Lấy hồ sơ người dùng, tạo tài khoản mới, cập nhật thông tin cá nhân |

---

## 5. Cơ chế Actor User & Giả lập Đăng nhập

Do backend hiện tại kiểm soát phân quyền và quyền sở hữu thông qua Header `X-User-Id` (UUID của `app_user`), Frontend quản lý phiên đăng nhập theo cơ chế:

```typescript
// Định nghĩa user phiên hiện tại
export interface CurrentUser {
  id: string          // UUID tương ứng app_user.id trong DB
  email: string
  fullName: string
  phone?: string
  role: 'USER' | 'ADMIN'
}
```

- **Lưu trữ**: `localStorage` (hoặc cookie `auth_user_id`).
- **Gắn tự động vào API request**: Trong custom `fetchClient`, nếu endpoint thuộc nhóm nghiệp vụ (`/bookings`, `/tickets`, `/payments`), tự động đính kèm:
  ```http
  X-User-Id: <UUID_CUA_CURRENT_USER>
  ```
- **Tài khoản Demo sẵn có**: Frontend cung cấp 1 thanh nhỏ (hoặc dropdown góc phải trang) cho phép switch nhanh giữa:
  - `Khách vãng lai` (Chưa đăng nhập)
  - `Người dùng thường (User Demo)` (UUID mẫu để test luồng đặt vé, xem vé của tôi)
  - `Quản trị viên (Admin Demo)` (UUID để test quyền quản trị/hủy vé)
