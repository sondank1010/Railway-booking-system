# RailGo frontend

Next.js App Router + TypeScript + Tailwind CSS. Giao diện nền được copy từ
`C:\Users\Welcome\Desktop\thiet-ke-app-dat-ve` để tiếp tục phát triển và đối chiếu thiết kế.

## Chạy local

Deploy production: xem [CI/CD Docker + GHCR lên VPS](../deploy/frontend/README.md).

```bash
npm install
# Copy .env.example thành .env.local và đặt BACKEND_API_URL nếu backend không ở cổng 8080.
npm run dev
```

Mở http://localhost:3000. Các lệnh kiểm tra:

```bash
npm run lint
npx tsc --noEmit
npm run build
npm run test:auth
```

## Cấu trúc

- `app/page.tsx`: trang chủ đặt vé.
- `app/dang-nhap/page.tsx`, `app/dang-ky/page.tsx`: trang đăng nhập và đăng ký.
- `app/hoan-thien-ho-so/page.tsx`: tạo hồ sơ người dùng sau đăng nhập lần đầu.
- `app/api/auth/[action]/route.ts`: lớp chuyển tiếp xác thực tới Spring Boot, quản lý cookie HttpOnly.
- `app/layout.tsx`: font Be Vietnam Pro, metadata, header và footer chung.
- `app/globals.css`: theme, màu sắc và typography từ thiết kế.
- `components/ui/`: Button, Input, Checkbox, Label và Badge dùng chung.
- `components/auth/`: khung trang, trường nhập và form xác thực.
- `components/dashboard/`: tìm chuyến, lịch khởi hành, tra cứu vé, tuyến phổ biến, ưu đãi.
- `lib/sample-data.ts`: dữ liệu mẫu để dựng giao diện; thay bằng dữ liệu API khi tích hợp backend.
- `lib/utils.ts`: hàm `cn` kết hợp class CSS.
- `lib/auth/`: kiểu dữ liệu, API client và quản lý phiên phía server.
- `components.json`: cấu hình shadcn theo bộ component nguồn.

## Phạm vi hiện tại

Đã nối đăng ký, đăng nhập, tạo hồ sơ, kiểm tra phiên, refresh và đăng xuất với API
Spring Boot. Đăng ký chỉ cần email/password; sau khi xác nhận email và đăng nhập,
người dùng bổ sung họ/tên và số điện thoại tùy chọn để tạo `app_user`.
Xem [luồng xác thực, cấu hình và cách kiểm tra](../docs/frontend/auth-flow.md).

Tìm chuyến và tra cứu vé chưa trả kết quả thật.
Một số liên kết trong thiết kế vẫn là placeholder (`#`). Nội dung hiện là vé tàu;
luồng vé xe sẽ được phát triển tiếp.

Giữ Next.js/React và cấu hình build của project frontend hiện tại. Không dùng
Vercel Analytics từ bản thiết kế. Các ảnh placeholder không được component nào
tham chiếu nên không copy. Font Google được tải khi build, cần kết nối mạng.
