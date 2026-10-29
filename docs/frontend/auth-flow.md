# Luồng xác thực đã tích hợp

Tài liệu này phản ánh code hiện tại và thay thế phần xác thực giả lập bằng
`X-User-Id` trong các tài liệu thiết kế cũ.

## Các bước dành cho người dùng

1. `/dang-ky`: email, mật khẩu (8–128 ký tự), nhập lại mật khẩu.
   Chỉ email/password được gửi đến `POST /api/v1/auth/register`.
   Bước này không tạo `app_user`, không tự đăng nhập và không trả token cho trình duyệt.
2. Mở email xác nhận do Supabase gửi, bấm liên kết xác nhận.
   Supabase chuyển về `/dang-ky-thanh-cong`, hiển thị xác nhận và nút đăng nhập.
   Trang nhận lỗi link hết hạn từ query/fragment, xóa token khỏi URL và không tự đăng nhập.
   Email đã tồn tại: backend trả `409 ACCOUNT_ALREADY_EXISTS` và form hiển thị
   “Tài khoản đã tồn tại! Vui lòng thử email khác.” ngay dưới ô email.
   Backend xử lý cả lỗi trùng email trực tiếp và phản hồi Supabase HTTP 200 có
   `identities: []` cho tài khoản đã xác nhận; không kiểm tra riêng bảng `app_user`.
3. `/dang-nhap`: đăng nhập bằng email/password qua Spring Boot.
4. Next.js gọi `GET /api/v1/me` với Bearer token:
   - Có hồ sơ: về trang chủ, header hiển thị tên người dùng.
   - `404 PROFILE_NOT_FOUND`: đến `/hoan-thien-ho-so`.
   - Lỗi mạng/dịch vụ/hồ sơ bị khóa: hiển thị lỗi; không coi là chưa có hồ sơ.
5. `/hoan-thien-ho-so`: họ và tên đệm (`lastName`), tên (`firstName`),
   số điện thoại tùy chọn. Gửi `POST /api/v1/me/profile` để tạo `app_user`.
   Backend lấy email và danh tính từ token đã xác minh, tự gán quyền USER.
   Frontend không gửi user ID, email hay role trong request tạo hồ sơ.
6. Tạo hồ sơ thành công: về trang chủ. Đăng nhập lại sau này bỏ qua bước tạo hồ sơ.

Ví dụ: Nguyễn Văn An → `lastName = Nguyễn Văn`, `firstName = An`.

Không sử dụng endpoint `/auth/verify-email` đã deprecated. Không nhận hay lưu
token từ URL xác nhận email; người dùng đăng nhập bằng mật khẩu sau khi xác nhận.
Các API nghiệp vụ vẫn kiểm tra quyền trên Spring Boot.

## Chạy local

Trong `project-frontend`, copy `.env.example` thành `.env.local`:

```dotenv
BACKEND_API_URL=http://localhost:8080
```

Đây là URL phía server, không có hậu tố `/api/v1`. Khởi động Spring Boot với
PostgreSQL và cấu hình Supabase hợp lệ trước khi thử tài khoản thật.
Không cần đưa Supabase key vào frontend, không cần bật CORS để trình duyệt gọi backend.

Trong cấu hình Supabase của môi trường đang dùng:

- Bật xác nhận email để dùng đúng luồng đăng ký này.
- Giữ Site URL là `http://localhost:3000`.
- Thêm `http://localhost:3000/dang-ky-thanh-cong` vào Redirect URLs.
  Backend truyền URL này qua query `redirect_to` khi gọi `/auth/v1/signup`.
  Cấu hình backend `SIGNUP_REDIRECT_URL` mặc định là URL local trên; khi triển khai,
  đổi sang URL HTTPS của frontend thật và thêm đúng URL đó vào allow list Supabase.
  Khởi động lại backend sau khi đổi biến môi trường.
- Email template cần dùng `<a href="{{ .ConfirmationURL }}">Xác nhận email</a>`.
  Sau khi xác nhận, người dùng đến trang thành công rồi bấm đăng nhập.
  Nếu có tùy chỉnh template/provider, kiểm tra lại redirect thực tế.

Các giá trị trên cần cấu hình trên môi trường Supabase; thay đổi code frontend
không tự thay đổi dashboard của provider.

## Ranh giới frontend/backend

Browser → `/api/auth/[action]` trên Next.js → các API có sẵn của Spring Boot.

| Next.js endpoint | Spring Boot endpoint |
|---|---|
| `POST /api/auth/register` | `POST /api/v1/auth/register` |
| `POST /api/auth/login` | `POST /api/v1/auth/login`, rồi `GET /api/v1/me` |
| `GET /api/auth/session` | `GET /api/v1/me`, refresh nếu cần |
| `POST /api/auth/profile` | `POST /api/v1/me/profile` |
| `POST /api/auth/logout` | `POST /api/v1/auth/logout` |

Next.js chỉ quản lý cookie và chuyển tiếp các request được phép. Validation,
xác thực email, tạo hồ sơ và phân quyền do Spring Boot xử lý.

- Access/refresh token nằm trong cookie HttpOnly, SameSite=Lax; Secure khi production.
- Không đưa token vào localStorage, React context hoặc JSON trả về browser.
- Không ghi nhớ: cookie phiên của trình duyệt. Ghi nhớ: access cookie theo thời hạn
  token; refresh cookie tối đa 30 ngày, nhưng provider vẫn quyết định phiên còn hợp lệ.
  Một số trình duyệt có thể khôi phục cookie phiên khi khôi phục phiên duyệt web.
- Tải lại trang kiểm tra `/me`; focus lại cửa sổ kiểm tra lại phiên.
- Khi access token hết hạn: refresh một lần rồi thử lại request; refresh token
  không hợp lệ sẽ xóa cookie. Không xóa phiên khi backend tạm ngắt kết nối.
- Đăng xuất xóa cookie kể cả khi provider tạm không phản hồi; lỗi kết thúc phiên
  phía provider vẫn được báo. Nếu request chưa đến được Next.js do mất mạng,
  giao diện báo lỗi để người dùng thử lại.
- Request khác origin bị từ chối; dữ liệu phiên trả về có `Cache-Control: no-store`.

## Kiểm tra

```bash
npm run lint
npx tsc --noEmit
npm run build
npm run test:auth
```

`test:auth` dùng Node 20+ và tự mở Next.js với thư mục build riêng trong
`.next/auth-tests`, cùng một HTTP server giả lập hợp đồng API Spring Boot.
Không tạo tài khoản thật và không gửi email. Google Fonts được mock riêng cho test
để không phụ thuộc mạng. Đây là kiểm tra tích hợp route, cookie và hợp đồng API;
không thay thế kiểm tra với Supabase/PostgreSQL thật.

Kiểm tra thủ công với môi trường thật:

1. Đăng ký email mới → nhận email → xác nhận → đăng nhập.
2. Trước xác nhận, đăng nhập phải báo cần xác nhận email.
3. Sau đăng nhập lần đầu, phải thấy form hồ sơ; DB chưa có `app_user` trước khi gửi form.
4. Điền họ/tên, bỏ trống điện thoại → tạo hồ sơ → header hiện tên; tải lại vẫn đúng.
5. Đăng xuất → đăng nhập lại → về trang chủ, không tạo thêm hồ sơ.
6. Thử mật khẩu sai, email trùng, mạng lỗi và màn hình mobile.

Font Be Vietnam Pro trong build thông thường vẫn cần tải từ Google Fonts.
