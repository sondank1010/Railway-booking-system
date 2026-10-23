# RailGo frontend

Next.js App Router + TypeScript + Tailwind CSS. Giao diện nền được copy từ
`C:\Users\Welcome\Desktop\thiet-ke-app-dat-ve` để tiếp tục phát triển và đối chiếu thiết kế.

## Chạy local

```bash
npm install
npm run dev
```

Mở http://localhost:3000. Các lệnh kiểm tra:

```bash
npm run lint
npx tsc --noEmit
npm run build
```

## Cấu trúc

- `app/page.tsx`: trang chủ đặt vé.
- `app/dang-nhap/page.tsx`, `app/dang-ky/page.tsx`: trang đăng nhập và đăng ký.
- `app/layout.tsx`: font Be Vietnam Pro, metadata, header và footer chung.
- `app/globals.css`: theme, màu sắc và typography từ thiết kế.
- `components/ui/`: Button, Input, Checkbox, Label và Badge dùng chung.
- `components/auth/`: khung trang, trường nhập và form xác thực.
- `components/dashboard/`: tìm chuyến, lịch khởi hành, tra cứu vé, tuyến phổ biến, ưu đãi.
- `lib/sample-data.ts`: dữ liệu mẫu để dựng giao diện; thay bằng dữ liệu API khi tích hợp backend.
- `lib/utils.ts`: hàm `cn` kết hợp class CSS.
- `components.json`: cấu hình shadcn theo bộ component nguồn.

## Phạm vi hiện tại

Đây là base giao diện, chưa tích hợp API Spring Boot. Form đăng nhập/đăng ký
chỉ validate phía client; tìm chuyến và tra cứu vé chưa trả kết quả thật.
Một số liên kết trong thiết kế vẫn là placeholder (`#`). Nội dung hiện là vé tàu;
luồng vé xe sẽ được phát triển tiếp.

Giữ Next.js/React và cấu hình build của project frontend hiện tại. Không dùng
Vercel Analytics từ bản thiết kế. Các ảnh placeholder không được component nào
tham chiếu nên không copy. Font Google được tải khi build, cần kết nối mạng.
